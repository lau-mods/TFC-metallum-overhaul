package net.claustra01.tfcm.datagen;

import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class TFCMDataGenerators {
    private TFCMDataGenerators() {
    }

    public static void gatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(event.includeServer(), new MetalDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(), new MaterialDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
                new EquipmentDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
                new TfcToolAssemblyDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
                new ButcheryDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
                new ProspectingDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
                new ScrapingKnifeDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(), new OreDataProvider(event.getGenerator().getPackOutput(),
                event.getExistingFileHelper()));
        event.getGenerator().addProvider(event.includeServer(),
                new ProcessingDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
                new MachineProcessingDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
                new SurfaceResourceDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
                new AreaToolDataProvider(event.getGenerator().getPackOutput()));
        event.getGenerator().addProvider(event.includeServer(),
                new GeodeDataProvider(event.getGenerator().getPackOutput()));
    }
}
