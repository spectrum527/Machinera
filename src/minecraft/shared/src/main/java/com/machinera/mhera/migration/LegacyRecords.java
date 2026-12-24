package com.machinera.mhera.migration;

import static com.machinera.mhera.migration.LegacyPalette.ADAPTERS;
import static com.machinera.mhera.migration.MigrationTags.*;

import com.machinera.mhera.content.PortableEquipment;
import com.machinera.mhera.content.PowerGrid;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.math.BigDecimal;
import java.util.*;
import net.minecraft.nbt.*;

/** Old EU amounts are identified by both owner and envelope, never by a generic key alone. */
final class LegacyRecords {
    private static final Set<String> INT_FIELDS =
            Set.of(
                    "production_fe",
                    "fuel_remaining_fe",
                    "fuel_total_fe",
                    "offer_fe",
                    "mhera_amplifier",
                    "power");
    private static final Set<String> ITEM_KEYS =
            Set.of(
                    "mhera:eu",
                    "mhera:mounted_jetpack",
                    "mhera_mounted_jetpack",
                    "mhera_energy",
                    "EceraEnergy",
                    "ecera:eu",
                    "mnera_energy_eu",
                    "treraTerminalEu");
    private static final Set<String> REFERENCES =
            Set.of("Item", "item", "ItemId", "itemId", "item_id", "Block", "block");
    private static final Set<String> BALANCES =
            Set.of(
                    "mhera_fe",
                    "mhera:fe",
                    "ecera_fe",
                    "ecera:fe",
                    "trera_fe",
                    "trera:fe",
                    "mnera_fe",
                    "mnera:fe",
                    "mhera_mounted_jetpack_fe",
                    "mhera:mounted_jetpack_fe");
    private static final Map<String, Long> CAPACITY = capacities();

    private static Map<String, Long> capacities() {
        var limits = new HashMap<String, Long>();
        for (String path : List.of("batbox", "cesu", "mfe", "mfsu"))
            limits.put("mhera:" + path, PowerGrid.storage(path).capacity());
        for (var item : PortableEquipment.CATALOG)
            limits.put("mhera:" + item.path, (long) item.capacity);
        return Map.copyOf(limits);
    }

    private final Set<String> mods;
    private final boolean forge;
    private long edits, converted, adapters, refunds;

    LegacyRecords(Set<String> mods, boolean forge) {
        this.mods = mods;
        this.forge = forge;
    }

    String summary() {
        return "Energy values: "
                + converted
                + ", adapters: "
                + adapters
                + ", refundable FE: "
                + refunds;
    }

    boolean visit(CompoundTag root) {
        long before = edits;
        var palette = new LegacyPalette(root);
        if (palette.changed) {
            edits++;
            for (Tag entry : list(root, "block_entities")) {
                var entity = compound(entry);
                var pos = LegacyPalette.Position.of(entity);
                String old = palette.blocks.remove(pos);
                if (old != null) adapter(entity, old, 1);
            }
            require(palette.blocks.isEmpty(), "Missing adapter block entity");
        }
        walk(root, "", 0);
        return edits != before;
    }

    private static BigDecimal eu(Tag value, String key) {
        if (!(value instanceof NumericTag n) || n.getId() < Tag.TAG_INT)
            throw new IllegalArgumentException("Invalid energy field " + key);
        Number number = MigrationHost.number(n);
        require(
                Double.isFinite(number.doubleValue()) && number.doubleValue() >= 0,
                "Invalid energy in " + key);
        // Preserve the on-disk value through alias checks and multiplication, including near half
        // FE.
        return n.getId() <= Tag.TAG_LONG
                ? BigDecimal.valueOf(number.longValue())
                : new BigDecimal(number.doubleValue());
    }

    private BigDecimal convert(CompoundTag obj, String to, String... aliases) {
        return convert(obj, obj, to, Long.MAX_VALUE, aliases);
    }

    private BigDecimal convert(
            CompoundTag obj, CompoundTag output, String to, long capacity, String... aliases) {
        BigDecimal amount = null;
        for (String name : aliases) {
            if (!obj.contains(name)) continue;
            var old = eu(obj.get(name), name);
            require(amount == null || amount.compareTo(old) == 0, "Conflicting aliases for " + to);
            amount = old;
        }
        if (amount == null) return null;
        long fe;
        try {
            fe = wholeFe(amount);
        } catch (ArithmeticException failure) {
            throw new IllegalArgumentException(
                    "Overflowing FE for " + to + " (" + amount + " EU)", failure);
        }
        require(fe <= capacity, "Over capacity: " + to);
        Tag value =
                INT_FIELDS.contains(to) ? IntTag.valueOf(Math.toIntExact(fe)) : LongTag.valueOf(fe);
        for (String name : aliases) obj.remove(name);
        putChecked(output, to, value);
        converted++;
        return amount;
    }

    private void putChecked(CompoundTag target, String key, Tag value) {
        require(
                !target.contains(key) || value.equals(target.get(key)),
                "Conflicting value for " + key);
        target.put(key, value);
        edits++;
    }

    private void decimal(CompoundTag obj, String key) {
        if (!obj.contains(key)) return;
        BigDecimal fe = eu(obj.get(key), key).multiply(BigDecimal.valueOf(4));
        require(
                fe.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) <= 0
                        && fe.compareTo(new BigDecimal(fe.doubleValue())) == 0,
                "Inexact " + key);
        obj.putDouble(key, fe.doubleValue());
        edits++;
        converted++;
    }

    private void adapter(CompoundTag obj, String old, long count) {
        var spec = ADAPTERS.get(old);
        require(
                !obj.contains("id")
                        || old.equals(text(obj, "id"))
                        || "mhera:power_device".equals(text(obj, "id")),
                "Unexpected adapter block entity");
        long mode = integer(obj, "toEu", integer(obj, "mode", 0));
        require(
                (mode == 0 || mode == 1) && integer(obj, "mode", mode) == mode,
                "Invalid adapter mode");
        require(!obj.contains("fe") && !obj.contains("refund_fe"), "Ambiguous adapter balance");
        obj.remove("toEu");
        obj.putInt("mode", mode == 0 ? 2 : 1);
        obj.putString("id", "mhera:power_device");
        convert(obj, obj, "fe", spec.oldLimit(), "eu", "mhera_energy", "stored_energy");
        long balance = integer(obj, "fe", 0);
        require(count == 1 || balance == 0, "Charged adapter stack");
        if (balance > spec.limit()) {
            obj.putLong("fe", spec.limit());
            obj.putLong("refund_fe", balance - spec.limit());
            refunds = Math.addExact(refunds, balance - spec.limit());
        }
        require(
                integer(obj, "fe", 0) + integer(obj, "refund_fe", 0) == balance,
                "Adapter balance mismatch");
        adapters++;
        edits++;
    }

    private void machine(CompoundTag obj, String id, String mod) {
        require(!ADAPTERS.containsKey(id), "Adapter without matching block state");
        switch (mod) {
            case "mhera" -> {
                convert(
                        obj,
                        obj,
                        "fe",
                        CAPACITY.getOrDefault(id, Long.MAX_VALUE),
                        "stored_energy",
                        "mhera_energy",
                        "eu");
                convert(obj, "credit_fe", "credit");
                convert(obj, "offer_fe", "offer_eu");
                convert(obj, "mhera_amplifier", "mhera_amplifier");
                if (id.equals("mhera:power_device")) {
                    decimal(obj, "output");
                    decimal(obj, "water_fraction");
                }
                if (obj.get("machine") instanceof CompoundTag nested) convert(nested, "fe", "eu");
                if (obj.get("generator") instanceof CompoundTag nested)
                    convert(nested, "fe", "stored_energy");
            }
            case "avera" -> {
                convert(obj, "fe", "StoredEu", "avera_eu");
                convert(obj, "pending_fe", "PendingEu", "avera_pending_eu");
                convert(obj, "pending_max_fe_per_tick", "PendingFuelMaxEu", "avera_pending_max_eu");
            }
            case "ecera" -> {
                convert(obj, "fe", "Storage", "StoredEu", "eu", "ecera_eu");
                convert(obj, "pending_fe", "PendingEu", "ecera_pending_eu");
                convert(obj, "production_fe", "Production", "production");
                transformerProgress(obj);
            }
            case "mnera" -> {
                if (!id.equals("mnera:mint_machine") && !id.equals("mnera:atm_machine")) return;
                if (obj.get(mod) instanceof CompoundTag nested) {
                    for (String key :
                            List.of("StoredEu", "stored_eu", "FuelRem", "fuel_rem", "fuel_total"))
                        require(!obj.contains(key), "Duplicate Monetera state");
                    obj = nested;
                }
                convert(obj, "fe", "StoredEu", "stored_eu");
                convert(obj, "fuel_remaining_fe", "FuelRem", "fuel_rem");
                convert(obj, "fuel_total_fe", "fuel_total");
            }
            case "trera" -> {
                if (!Set.of("trera:smart_port", "trera:cargo_station", "trera:comm_base_station")
                        .contains(id)) return;
                if (obj.get(mod) instanceof CompoundTag nested) {
                    require(
                            !obj.contains("StoredEu") && !obj.contains("eu"),
                            "Duplicate Transitera state");
                    obj = nested;
                }
                convert(obj, "fe", "StoredEu", "eu");
            }
            case "cvera" -> {
                if (obj.contains("cvera")) kitchen(child(obj, "cvera"));
            }
            case "cpera" -> {
                if (obj.contains("Energy")) {
                    long stored = integer(child(obj, "Energy"), "energy", -1);
                    require(
                            stored >= 0
                                    && stored <= (id.equals("cpera:cabinet") ? 1000000 : 100000),
                            "Invalid native FE");
                }
            }
        }
    }

    private void transformerProgress(CompoundTag obj) {
        BigDecimal totalEu = convert(obj, "total_fe", "TotalEu", "total_eu");
        BigDecimal usedEu = convert(obj, "energy_used_fe", "EnergyUsed", "energy_used");
        boolean existingInput = obj.contains("energy_in_fe");
        BigDecimal inputEu = convert(obj, "energy_in_fe", "EnergyIn", "energy_in");
        if (!obj.contains("total_fe")) return;
        long total = integer(obj, "total_fe", 0);
        long used = integer(obj, "energy_used_fe", 0);
        long incoming = integer(obj, "energy_in_fe", 0);
        require(
                used >= 0 && incoming >= 0 && used <= total,
                "Invalid molecular transformer progress");
        if (incoming > total - used) {
            // Rounding both halves of a paid batch up can produce one extra FE.
            require(
                    !existingInput
                            && totalEu != null
                            && usedEu != null
                            && inputEu != null
                            && usedEu.add(inputEu).compareTo(totalEu) <= 0,
                    "Invalid molecular transformer progress");
            obj.putLong("energy_in_fe", total - used);
        }
    }

    private void kitchen(CompoundTag data) {
        if (!data.contains("machine") && data.contains("holding")) return;
        require(
                integer(data, "version", 0) == 1
                        && data.contains("machine")
                        && data.contains("energy"),
                "Unknown Cultivera machine");
        convert(data, "fe", "energy");
        convert(data, "draw", "draw");
        convert(data, "reserve", "reserve");
        if (data.contains("signature")) convert(child(data, "signature"), "power", "power");
        data.putInt("version", 2);
    }

    private void item(CompoundTag obj, String id, String mod) {
        long count = integer(obj, "count", integer(obj, "Count", 1));
        require(count >= 0, "Invalid item count");
        String key = forge ? "tag" : "components";
        var props = child(obj, key);
        var custom = forge ? props : child(props, "minecraft:custom_data");
        String be = forge ? "BlockEntityTag" : "minecraft:block_entity_data";
        String energy = forge ? "mhera_energy" : "mhera:eu";
        if (ADAPTERS.containsKey(id)) {
            var body = child(props, be);
            if (props.contains(energy)) {
                require(
                        !body.contains("eu")
                                && !body.contains("mhera_energy")
                                && !body.contains("stored_energy"),
                        "Duplicate adapter energy");
                body.put("eu", props.get(energy));
                props.remove(energy);
            }
            adapter(body, id, count);
            props.put(be, body);
            obj.put(key, props);
            obj.putString("id", ADAPTERS.get(id).target());
        } else {
            if (mod.equals("mhera"))
                convert(
                        props,
                        props,
                        forge ? "mhera_fe" : "mhera:fe",
                        CAPACITY.getOrDefault(id, Long.MAX_VALUE),
                        energy);
            if (props.get(be) instanceof CompoundTag block && !block.contains("id"))
                machine(block, id, mod);
        }
        if (mod.equals("ecera"))
            convert(props, forge ? "ecera_fe" : "ecera:fe", forge ? "EceraEnergy" : "ecera:eu");
        if (id.equals("trera:operation_terminal"))
            convert(custom, props, forge ? "trera_fe" : "trera:fe", 40000, "treraTerminalEu");
        if (id.equals("mnera:comm_terminal"))
            convert(
                    custom,
                    props,
                    forge ? "mnera_fe" : "mnera:fe",
                    80000,
                    "mnera_energy_eu",
                    "energy_eu");
        convert(
                props,
                props,
                forge ? "mhera_mounted_jetpack_fe" : "mhera:mounted_jetpack_fe",
                PortableEquipment.ELECTRIC_JETPACK.capacity,
                forge ? "mhera_mounted_jetpack" : "mhera:mounted_jetpack");
        if (count != 1)
            for (String balance : BALANCES)
                require(integer(props, balance, 0) == 0, "Charged stack " + id);
        if (custom.contains("cvera_machine")) kitchen(child(custom, "cvera_machine"));
    }

    private void walk(Tag tag, String parent, int depth) {
        require(depth <= 256, "Too deeply nested save data");
        if (tag instanceof ListTag values) {
            for (var entry : values) walk(entry, parent, depth + 1);
            return;
        }
        if (tag instanceof StringTag s) {
            checkText(MigrationHost.string(s));
            return;
        }
        if (!(tag instanceof CompoundTag obj)) return;
        String id = text(obj, "id");
        int colon = id.indexOf(':');
        if (colon > 0) {
            String mod = id.substring(0, colon);
            require(!WorldMigration.ERA.contains(mod) || mods.contains(mod), "Missing mod " + mod);
            boolean positioned = obj.contains("x") && obj.contains("y") && obj.contains("z");
            boolean implicit =
                    !forge
                            && obj.contains("components")
                            && !parent.equals("minecraft:block_entity_data");
            if (!positioned
                    && (obj.contains("Count")
                            || obj.contains("count")
                            || ADAPTERS.containsKey(id)
                            || implicit)) item(obj, id, mod);
            else machine(obj, id, mod);
        }
        if (parent.equals("recipeBook")) {
            for (String name : List.of("recipes", "toBeDisplayed")) {
                var recipes = list(obj, name);
                for (int i = 0; i < recipes.size(); i++) {
                    if (!(recipes.get(i) instanceof StringTag ref)) continue;
                    var spec = ADAPTERS.get(MigrationHost.string(ref));
                    if (spec != null) {
                        var target =
                                StringTag.valueOf(
                                        spec.target().replace("mhera:", "mhera:industry/shaped/"));
                        if (recipes.contains(target)) recipes.remove(i--);
                        else recipes.set(i, target);
                        edits++;
                    }
                }
            }
        }
        if (obj.contains("mhera_machine_sides")) {
            long bits = integer(obj, "mhera_machine_sides", -1);
            require(
                    obj.get("mhera_machine_sides") instanceof IntTag && bits >= 0 && bits < 4096,
                    "Invalid face mask");
            putChecked(obj, "mhera_item_sides", IntTag.valueOf((int) bits));
            putChecked(obj, "mhera_fluid_sides", IntTag.valueOf((int) bits));
            obj.remove("mhera_machine_sides");
        }
        if (obj.contains(forge ? "S" : "s") && obj.contains(forge ? "C" : "c"))
            warehouse(obj, depth);
        for (String key : MigrationHost.keys(obj)) {
            require(
                    !ITEM_KEYS.contains(key) && !ADAPTERS.containsKey(key),
                    "Unresolved old field " + key);
            var value = obj.get(key);
            if (REFERENCES.contains(key) && ADAPTERS.containsKey(text(obj, key))) {
                obj.putString(key, ADAPTERS.get(text(obj, key)).target());
                edits++;
            } else walk(value, key, depth + 1);
        }
    }

    static void checkText(String value) {
        if (value.contains("energy_adapter"))
            for (String old : ADAPTERS.keySet()) require(!value.contains(old), "Unresolved " + old);
        if (value.contains("mhera:eu")
                || value.contains("mhera_energy")
                || value.contains("mhera_mounted_jetpack\"")
                || value.contains("treraTerminalEu")
                || value.contains("ecera:eu")
                || value.contains("mnera_energy_eu"))
            throw new IllegalArgumentException("Opaque legacy item data");
    }

    private void warehouse(CompoundTag row, int depth) {
        String key = forge ? "I" : "i", data = forge ? "N" : "n";
        String id = text(row, key), raw = text(row, data);
        if (!id.contains(":") || raw.startsWith("enchant:")) return;
        if (!ADAPTERS.containsKey(id)
                && !raw.contains("mhera")
                && !raw.contains("energy_eu")
                && !raw.contains("treraTerminalEu")
                && !raw.contains("EceraEnergy")
                && !raw.contains("ecera:eu")
                && !raw.contains("cvera_machine")
                && !raw.contains("StoredEu")
                && !raw.contains("avera_eu")) return;
        try {
            var body = raw.isEmpty() ? new CompoundTag() : MigrationHost.parse(raw);
            var stack = forge ? new CompoundTag() : body;
            if (forge) stack.put("tag", body);
            if (forge || raw.isEmpty()) stack.putString("id", id);
            require(id.equals(text(stack, "id")), "Warehouse item ID mismatch");
            Tag prior = stack.get("count");
            stack.putInt(
                    forge ? "Count" : "count",
                    Math.toIntExact(integer(row, forge ? "C" : "c", -1)));
            long before = edits;
            walk(stack, "warehouse", depth + 1);
            if (before == edits) return;
            if (!forge) {
                if (prior == null) stack.remove("count");
                else stack.put("count", prior);
            }
            String result = body.toString();
            require(MigrationHost.parse(result).equals(body), "Warehouse SNBT did not round-trip");
            row.putString(key, text(stack, "id"));
            row.putString(data, result);
        } catch (CommandSyntaxException problem) {
            throw new IllegalArgumentException("Invalid warehouse SNBT", problem);
        }
    }
}
