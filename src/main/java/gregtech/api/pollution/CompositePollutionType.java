package gregtech.api.pollution;

import java.util.List;

import javax.annotation.Nullable;

public interface CompositePollutionType extends ChunkPollutionType {

    List<ChunkPollutionType> getComponents();

    double getWeight(ChunkPollutionType component);

    @Nullable
    default ChunkPollutionType getComponent(String id) {
        for (ChunkPollutionType component : getComponents()) {
            if (component.getId()
                .equals(id)) return component;
        }
        return null;
    }
}
