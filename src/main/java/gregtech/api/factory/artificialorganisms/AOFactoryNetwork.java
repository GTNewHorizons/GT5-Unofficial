package gregtech.api.factory.artificialorganisms;

import gregtech.api.factory.standard.StandardFactoryNetwork;
import gregtech.api.objects.ArtificialOrganism;

public class AOFactoryNetwork extends StandardFactoryNetwork<AOFactoryNetwork, AOFactoryElement, AOFactoryGrid> {

    /**
     * AO links are strictly one-to-one: a network is only usable when it holds exactly one {@link MTEHatchAOOutput}
     * and exactly one {@link MTEHatchAOInput}. Anything else (no source, several sources, no consumer, several
     * consumers) means nothing is distributed.
     *
     * @return the species of the single output hatch, or null when the network isn't a valid one-to-one link
     */
    public ArtificialOrganism getAO() {
        if (!isLinked()) return null;

        for (IAOStorageComponent source : getComponents(IAOStorageComponent.class)) {
            return source.getAO();
        }

        return null;
    }

    public boolean isLinked() {
        return countSources() == 1 && countConsumers() == 1;
    }

    public String getLinkState() {
        int sources = countSources();
        int consumers = countConsumers();

        if (sources == 0) return "No AO source";
        if (sources > 1) return sources + " AO sources (needs exactly 1)";
        if (consumers == 0) return "No AO consumer";
        if (consumers > 1) return consumers + " AO consumers (needs exactly 1)";

        return "Linked";
    }

    private int countSources() {
        return getComponents(IAOStorageComponent.class)
            .size();
    }

    private int countConsumers() {
        int consumers = 0;

        for (AOFactoryElement element : getElements()) {
            if (element instanceof MTEHatchAOInput) consumers++;
        }

        return consumers;
    }
}
