"""Check bilingual 1.21.1 FE screens, shared permissions and IV refunds on a dedicated server."""
import argparse
from pathlib import Path
import time

from client_acceptance import companion, launch
from crop_client_acceptance import capture
from platform_play_check import Client, leave
from platform_ui_matrix import check_layout


def pane(client, label, state, channel, column):
    p = state['panel']
    width, height = p['viewportWidth'], p['viewportHeight']
    w = min(284, width - 8)
    rows = 6 if height >= 232 else max(1, min(3, (height - 112) // 20))
    x, y = (width - w) // 2, (height - 104 - rows * 20) // 2
    cell = min(44, (w - 16) // 6)
    scale = p.get('panelScale', 1)
    def click(px, py):
        client.act(f"click-ui:{(px - p['x'])/scale},{(py - p['y'])/scale}")
    click(p['x'] + p['width'] + 17, p['y'] + 36)
    time.sleep(.25)
    click(x + 8 + (channel + .5) * (w - 14) / 3, y + 41)
    client.check(label + '-tab', lambda v: v.get('accessChannel') == channel, 5)
    # One viewer sets top input, the other sets the independent FE channel to blocked.
    click(x + w - 8 - (3.5 - column) * cell, y + 82)
    client.check(label + '-mode', lambda v: v.get('accessBits') == (-column) % 4, 6)
    capture(client, label)


def exercise(run, peer):
    en, zh = Client(run), Client(peer)
    clients = ((en, 'P2Tester', 0.5, -90, 3), (zh, 'P2Peer', 4.5, 90, 4))
    for client, player, _, _, scale in clients:
        client.check('title', lambda s: s['screen'] == 'TitleScreen' and not s['overlay'])
        client.enter('connect', 'joined')
        client.act(f'gui-scale:{scale}')
        run.command(f'gamemode survival {player}')
        run.command(f'clear {player}')
    run.command('time set noon')
    run.command('weather clear')
    run.command('fill -2 99 -3 8 99 3 minecraft:stone')
    run.command('setblock 2 100 0 mhera:ev_transformer[facing=west]{fe:163840L,refund_fe:98304L,mode:1}')
    panels = []
    for client, player, x, yaw, _ in clients:
        run.command(f'tp {player} {x} 100 0.5 {yaw} 22')
        client.check('target', lambda s: s.get('uiTarget') == 'mhera:ev_transformer'
                     and s.get('uiY') == 100 and s.get('uiHeld') == 'minecraft:air', 12)
        client.act('ui:ev_transformer')
        state = client.check('device', lambda s: s.get('screen') == 'PowerScreen' and s.get('canEdit'), 12)
        check_layout({'id': 'ev_transformer'}, state)
        panels.append(state)
        capture(client, 'splitter')
    if panels[0]['title'] == panels[1]['title']:
        raise AssertionError('Expected distinct English and Chinese titles')
    pane(en, 'items', panels[0], 0, 1)
    pane(zh, 'energy', panels[1], 2, 3)
    en.check('items-independent', lambda s: s['accessChannel'] == 0 and s['accessBits'] == 3)
    for client, player, _, _, _ in clients:
        client.act('esc')
        if client.act('state')['screen']:
            client.act('esc')
        client.check('closed', lambda s: not s['screen'], 10)
        run.command(f'item replace entity {player} weapon.mainhand with mhera:re_battery')
        client.check('battery', lambda s: s['uiHeld'] == 'mhera:re_battery', 10)
    # The same battery receives only 400 FE, never the entire refund.
    for client, *_ in clients:
        client.act('ui-use-on:re_battery')
    for client, *_ in clients:
        client.check('received', lambda s: any(item.get('mhera:fe') == '400'
                     for item in s.get('uiInventory', [])), 10)
    run.command('data get block 2 100 0')
    run.command('gamemode adventure P2Peer')
    time.sleep(.5)
    zh.act('ui-use-on:re_battery')
    time.sleep(.5)
    run.command('data get block 2 100 0')
    run.command('gamemode survival P2Peer')
    leave(zh, 'second-left')
    zh.enter('connect', 'second-rejoined')
    zh.check('balance-after-rejoin', lambda s: any(item.get('mhera:fe') == '400'
             for item in s.get('uiInventory', [])), 10)
    run.command('data get block 2 100 0')
    time.sleep(.5)
    readings = [line for line in (run.directory / 'server.log').read_text(errors='replace').splitlines()
                if 'has the following block data:' in line and 'refund_fe' in line]
    if len(readings) != 3 or not all('refund_fe: 97504L' in s and 'mhera_fe_sides: 1' in s
                                     and 'mhera_item_sides: 3' in s and 'fe: 163840L' in s
                                     for s in readings):
        raise AssertionError(str(readings))
    (run.directory / 'refund-checks.txt').write_text('\n'.join(readings) + '\n')
    leave(zh, 'exit')
    leave(en, 'exit')
    print('Bilingual splitter, independent face masks and two-player refund passed')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--directory', type=Path, required=True)
    parser.add_argument('--prepared', action='store_true')
    args = parser.parse_args()
    with launch(args.directory.resolve(), prepared=args.prepared, language='en_us') as run:
        with companion(run, 'zh_cn') as peer:
            exercise(run, peer)
