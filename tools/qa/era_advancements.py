"""Check the native advancement trees in all 36 Era JARs, including version-specific criteria."""
from __future__ import annotations

import argparse
import json
from pathlib import Path
from zipfile import ZipFile

from era_candidates import REPOS, ROOT, TARGETS, require


# Server-side awards have to use exactly the names expected by the loaded data pack.
TREES = {
    'avera': ('mana', 12, {}),
    'ecera': ('energy', 17, {'factory': {'opened'}, 'storage': {'compressor', 'tank'}}),
    'trera': ('logistics', 14, {name: {'dispatched'} for name in ('sailing', 'flying', 'remote', 'rift')}),
    'mnera': ('commerce', 13, {
        'deposit': {'deposited'}, 'company': {'created'}, 'partnership': {'signed'},
        'trade': {'bought', 'sold'}, 'basket': {'settled'}, 'upgrade': {'upgraded'}, 'remote': {'settled'},
    }),
    'wikiera': ('handbook', 3, {'read': {'used'}, 'inspect': {'used'}}),
    'cpera': ('computing', 11, {'program': {'started'}, 'automation': {'bound'}}),
}


def criterion(value, target, mod, files):
    """Normalize the two Forge schemas and the NeoForge schema for comparison."""
    trigger = value['trigger']
    conditions = value.get('conditions', {})
    if trigger == 'minecraft:placed_block':
        if target == 'forge-1.19.2':
            block = conditions['block']
        else:
            predicate, = conditions['location']
            require(predicate['condition'] == 'minecraft:block_state_property', str(predicate))
            block = predicate['block']
        require(block.startswith(mod + ':') and f'assets/{mod}/blockstates/{block.split(":")[1]}.json' in files,
                f'Unknown placed block {block}')
        return trigger, block
    if trigger == 'minecraft:inventory_changed':
        predicate, = conditions['items']
        if 'tag' in predicate or str(predicate.get('items', '')).startswith('#'):
            tag = {'tag': 'mnera:coins'} if target.startswith('forge-') else {'items': '#mnera:coins'}
            kind = 'items' if target.startswith('forge-') else 'item'
            require(mod == 'mnera' and predicate == tag and f'data/mnera/tags/{kind}/coins.json' in files,
                    f'Unexpected inventory predicate {predicate}')
            return trigger, '#mnera:coins'
        items = predicate['items']
        if not target.startswith('forge-') and isinstance(items, str):
            items = [items]
        require(isinstance(items, list), f'Invalid item predicate {predicate}')
        require(items and len(set(items)) == len(items), f'Invalid alternatives {items}')
        for item in items:
            require(item.startswith(mod + ':') and has_model(item, target, files), f'Unknown item {item}')
        return trigger, sorted(items)
    require(value == {'trigger': 'minecraft:impossible'}, f'Unexpected criterion {value}')
    return trigger, None


def has_model(item, target, files):
    namespace, path = item.split(':')
    directory = 'items' if target.startswith('neoforge-26.') else 'models/item'
    return f'assets/{namespace}/{directory}/{path}.json' in files


def verify(jar, target, mod):
    forge = target.startswith('forge-')
    modern = target.startswith('neoforge-26.')
    directory = 'advancements' if forge else 'advancement'
    prefix = f'data/{mod}/{directory}/'
    files = set(jar.namelist())
    paths = {p for p in files if p.startswith(f'data/{mod}/advancement') and p.endswith('.json')}
    require(all(p.startswith(prefix) for p in paths), f'{target} {mod} wrong advancement directory')
    lang = [json.loads(jar.read(f'assets/{mod}/lang/{locale}.json')) for locale in ('zh_cn', 'en_us')]
    nodes = {mod + ':' + p[len(prefix):-5]: json.loads(jar.read(p)) for p in paths}
    roots = [key for key, node in nodes.items() if 'parent' not in node]
    require(len(roots) == 1, f'{target} {mod} expected one root, found {roots}')
    root = roots[0]
    for key, node in nodes.items():
        seen = set()
        parent = key
        while parent != root:
            require(parent in nodes and parent not in seen, f'{key} invalid parent chain at {parent}')
            seen.add(parent)
            parent = nodes[parent]['parent']
        for part in ('title', 'description'):
            translation = node['display'][part]['translate']
            require(all(table.get(translation, '').strip() for table in lang), f'{key} missing {translation}')
    if mod not in TREES:
        # Cultivera omits the three optional kitchen advancements on 26.x.
        expected = 28 if mod == 'mhera' else (5 if modern else 8)
        require(len(nodes) == expected, f'{target} {mod} expected {expected} nodes')
        return nodes

    tree, count, actions = TREES[mod]
    require(len(nodes) == count and root == f'{mod}:{tree}/root', f'{target} {mod} wrong tree')
    actual = {}
    for key, node in nodes.items():
        display = node['display']
        require(key.startswith(f'{mod}:{tree}/'), f'Unexpected path {key}')
        for part in ('title', 'description'):
            translation = 'advancements.' + key.replace(':', '.').replace('/', '.') + '.' + part
            require(display[part] == {'translate': translation}, f'{key} wrong {part} key')
        icon = display['icon']['item' if forge else 'id']
        require(icon in ('minecraft:spyglass', 'minecraft:writable_book')
                or (icon.startswith(mod + ':') and has_model(icon, target, files)),
                f'{key} invalid icon {icon}')
        display['icon'] = icon
        if key == root:
            background = display['background']
            texture = Path(background).stem
            expected = (f'minecraft:gui/advancements/backgrounds/{texture}' if modern
                        else f'minecraft:textures/gui/advancements/backgrounds/{texture}.png')
            require(background == expected and texture in {'stone', 'husbandry', 'adventure', 'end'},
                    f'{key} background')
            display['background'] = texture
            require(not display['show_toast'] and not display['announce_to_chat'] and 'rewards' not in node,
                    f'{key} root must be silent')
        else:
            require(display['show_toast'] and display['announce_to_chat'] == (display['frame'] == 'challenge'),
                    f'{key} unexpected announcement')
            require(0 < node['rewards']['experience'] <= 35, f'{key} unexpected experience')
        criteria = node['criteria']
        required = [[c] for c in criteria]
        require(criteria and node.get('requirements', required) == required,
                f'{key} incomplete or alternative requirements')
        for name, value in criteria.items():
            criteria[name] = criterion(value, target, mod, files)
            if value['trigger'] == 'minecraft:impossible':
                actual.setdefault(key.split('/')[-1], set()).add(name)
    require(actual == actions, f'{target} {mod} server criteria differ: {actual}')
    return nodes


def audit(ecosystem):
    baseline = {}
    for target in TARGETS:
        loader, mc = target.split('-', 1)
        total = 0
        for mod, repo in REPOS.items():
            if mod == 'cpera' and mc != '26.1.2':
                continue
            project = ecosystem / repo
            if mod != 'cpera':
                project = project / 'src' / loader / mc
            with ZipFile(project / 'build/libs' / f'{mod}-{target}-4.0.0.jar') as jar:
                nodes = verify(jar, target, mod)
            if mod in TREES:
                require(baseline.setdefault(mod, nodes) == nodes, f'{mod} tree differs on {target}')
            total += len(nodes)
        print(f'{target}: {total} packaged advancements verified')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--ecosystem', type=Path, default=ROOT.parent, help='directory containing the eight checkouts')
    audit(parser.parse_args().ecosystem)
