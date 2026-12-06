Runs at {VNF:voltageTier} with up to {color_parallel:{var:parallels}} Parallels
{ifndef:parallel_recipes:Processes {color_amount:1} Recipe at once}{ifdef:parallel_recipes:Processes up to {color_amount:{var:parallel_recipes}} different recipes at once}
{lang-eval:gt.blockmachines.multimachine.project.ig.motorT{var:motorTier}}
{hr}
Select the {color_name:Planet} and {color_name:Gas Type} to determine the fluid pumped
{color_note:Lock Output Hatches to enable void protection}
{light_purple:{bold:{lang-eval:gt.blockmachines.multimachine.project.ig.pump.t{var:moduleTier}.lore}}}
