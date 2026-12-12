package orchardprobe;

import com.machinera.mhera.api.MachineraExtensionProvider;
import com.machinera.mhera.api.crop.CropRegistrar;
import java.util.List;
import java.util.Map;

/** A second add-on competes for rain crosses without being able to steal the pinned frame. */
public final class CompetingProvider implements MachineraExtensionProvider {
    @Override
    public String id() {
        return "mhera_crop_checks";
    }

    @Override
    public void register() {}

    @Override
    public void registerCrops(CropRegistrar crops) {
        if (!"write".equals(System.getProperty("mhera.crop.phase"))) return;
        crops.defaults(
                "frames",
                "validation:open",
                Map.of(
                        "schema",
                        1,
                        "algorithms",
                        Map.of(
                                "breeding",
                                Map.of(
                                        "algorithm",
                                        "orchard:three_parent",
                                        "params",
                                        Map.of(
                                                "parents",
                                                List.of(
                                                        "mhera:wheat",
                                                        "mhera:reed",
                                                        "mhera:potato"),
                                                "offspring",
                                                "orchard:rain_grain"))),
                        "allow_override",
                        List.of("breeding")));
        // Reverse declaration order on purpose.
        rule(crops, "validation:z", "mhera:reed");
        rule(crops, "validation:a", "mhera:potato");
    }

    private static void rule(CropRegistrar crops, String id, String result) {
        crops.defaults(
                "rules",
                id,
                Map.of(
                        "schema",
                        1,
                        "priority",
                        20,
                        "stage",
                        "breeding",
                        "when",
                        Map.of("type", "mhera:raining"),
                        "algorithm",
                        "mhera:fixed_cross",
                        "params",
                        Map.of(
                                "parents",
                                List.of("mhera:wheat", "mhera:reed"),
                                "offspring",
                                result)));
    }
}
