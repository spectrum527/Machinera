package com.machinera.mhera.compat.wikiera;

import com.machinera.mhera.content.CompatMaterialVisibility;
import com.wikiera.core.api.EraWikiProvider;
import com.wikiera.core.model.WikiBlock;
import com.wikiera.core.model.WikiEntry;
import com.wikiera.core.model.WikiSection;
import java.util.List;

/** Registers only the metallurgy entries supported by the active item tags. */
public final class OreWikiProvider implements EraWikiProvider {
    @Override
    public void register(WikiBuilder builder) {
        var catalog = CompatMaterialVisibility.current();
        for (String metal : CompatMaterialVisibility.METALS) {
            String ingot = catalog.ingots().get(metal);
            if (ingot == null) continue;
            var bindings =
                    List.of(
                            "mhera:crushed_" + metal,
                            "mhera:purified_" + metal,
                            "mhera:" + metal + "_dust",
                            "mhera:small_" + metal + "_dust");
            var name =
                    switch (metal) {
                        case "osmium" -> "锇";
                        case "nickel" -> "镍";
                        default -> "锌";
                    };
            int order = 70 + CompatMaterialVisibility.METALS.indexOf(metal);
            for (boolean zh : new boolean[] {true, false}) {
                String title =
                        zh
                                ? name + "矿处理"
                                : Character.toUpperCase(metal.charAt(0))
                                        + metal.substring(1)
                                        + " processing";
                String summary =
                        zh
                                ? "粉碎矿、纯净粉碎矿和金属粉均可烧炼为§<item;" + ingot + ">。"
                                : "Crushed ore, purified crushed ore, or dust smelts into §<item;"
                                        + ingot
                                        + ">.";
                String path =
                        zh
                                ? "每份原矿或粗矿可在§<link;mhera:macerator#overview;打粉机>中得到 2 份粉碎矿。"
                                        + "每份粉碎矿在§<link;mhera:ore_washing_plant#overview;洗矿机>中消耗 100 mB 水，产出 1 份纯净粉碎矿、2 小撮金属粉和 1 份石粉。"
                                        + "用§<link;mhera:centrifuge#overview;热能离心机>处理纯净粉碎矿，每 9 小撮金属粉再用§<link;mhera:compressor#overview;压缩机>压成 1 份金属粉。"
                                        + "按默认配方，9 份原料可产出 22 份主金属粉，共耗水 1,800 mB、耗电 2,335,200 FE（不含预热与保温耗能）。"
                                : "A §<link;mhera:macerator#overview;Macerator> turns each ore block or raw metal into two crushed ores. "
                                        + "Washing each crushed ore in an §<link;mhera:ore_washing_plant#overview;Ore Washing Plant> takes 100 mB of water and produces one purified ore, two tiny piles, and one stone dust. "
                                        + "Purified ore then goes into a §<link;mhera:centrifuge#overview;Thermal Centrifuge>, and nine tiny piles compress into one full dust in a §<link;mhera:compressor#overview;Compressor>. "
                                        + "Under the default chain, nine raw metals yield 22 dusts for 1,800 mB of water and 2,335,200 FE before heating costs.";
                builder.addEntry(
                        new WikiEntry(
                                "mhera",
                                metal + "_processing",
                                zh ? "zh_cn" : "en_us",
                                "ores_metals_items",
                                order,
                                title,
                                summary,
                                bindings.get(0),
                                List.of(metal, name),
                                bindings,
                                List.of(
                                        new WikiSection(
                                                "overview",
                                                zh ? "加工流程" : "Processing",
                                                List.of(
                                                        new WikiBlock.Paragraph(summary),
                                                        new WikiBlock.Paragraph(path))))));
            }
        }
    }
}
