package orchard;

import com.machinera.mhera.api.MachineraExtensionProvider;
import com.machinera.mhera.api.crop.BreedingResult;
import com.machinera.mhera.api.crop.CropEngine;
import com.machinera.mhera.api.crop.CropRegistrar;
import com.machinera.mhera.api.crop.PlotSnapshot;
import java.util.ArrayList;
import java.util.List;

/** Standalone SPI example. Does not call any manual bootstrap or depend on world internals. */
public final class CropExtension implements MachineraExtensionProvider {
    static int registrations;
    static int attempts;

    @Override
    public String id() {
        return "orchard";
    }

    @Override
    public void register() {}

    @Override
    public void registerCrops(CropRegistrar crops) {
        registrations++;
        crops.breeding(
                "orchard:three_parent",
                params -> {
                    if (!(params.get("parents") instanceof List<?> ids)
                            || ids.size() != 3
                            || !(params.get("offspring") instanceof String child)) {
                        throw new IllegalArgumentException(
                                "Expected three parents and one offspring");
                    }
                    return (ctx, random) -> {
                        attempts++;
                        if (!ctx.plot().crossed() || !ctx.environment().raining())
                            return BreedingResult.NONE;
                        var candidates = new ArrayList<>(ctx.neighbors());
                        var parents = new ArrayList<PlotSnapshot>();
                        for (Object id : ids) {
                            var found =
                                    candidates.stream()
                                            .filter(
                                                    p ->
                                                            id.equals(p.speciesId())
                                                                    && CropEngine.ripe(
                                                                            ctx.catalog(), p))
                                            .findFirst()
                                            .orElse(null);
                            if (found == null) return BreedingResult.NONE;
                            candidates.remove(found);
                            parents.add(found);
                        }
                        var genes = CropEngine.inherit(ctx, parents, child, random);
                        return genes == null
                                ? BreedingResult.NONE
                                : BreedingResult.offspring(child, genes);
                    };
                });
    }
}
