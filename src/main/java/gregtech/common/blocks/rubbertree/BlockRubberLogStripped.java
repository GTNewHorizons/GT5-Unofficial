package gregtech.common.blocks.rubbertree;

/**
 * Rubber log without its bark, like the stripped logs of modern Minecraft. Obtained by stripping a
 * {@link BlockRubberLog} with an axe when Et Futurum Requiem is installed.
 */
public class BlockRubberLogStripped extends BlockRubberLog {

    public static final String NAME = "gt.block_rubber_log_stripped";

    public BlockRubberLogStripped() {
        super(NAME, "gregtech:rubbertree/rubber_stripped_side", "gregtech:rubbertree/rubber_stripped_top");
    }
}
