Burns certain plasmas to generate power
Does not return them in their molten form
{hr}
Set the {color_name:Consumption Rates} in the controller, up to each plasma's {color_amount:Maximum}
Set the {color_name:Batch Size} to multiply both the cycle length and plasma consumed per cycle
Each plasma has its own unique {color_voltage:Density ({EU}/{L})} and is consumed at the start of each cycle
Each plasma also provides a unique {color_mechanic:Bonus} to the machine, scaling linearly with its {color_name:Consumption Rate}
{hr}
{gold:Force} : {color_voltage:{var:force_density}} : {color_amount:{var:force_max_dr} {L}/s} : {color_mechanic:+(0-{var:force_max_boost})%} Efficiency
{blue:Runite} : {color_voltage:{var:runite_density}} : {color_amount:{var:runite_max_dr} {L}/s} : {color_mechanic:+(0-{var:runite_max_boost})%} chance to not consume plasma
{dark_purple:Celestial Tungsten} : {color_voltage:{var:celestial_density}} : {color_amount:{var:celestial_max_dr} {L}/s} : {color_mechanic:+(0-{var:celestial_max_boost})%} Efficiency, {color_mechanic:+(0-{var:celestial_max_boost})%} chance to not consume plasma
{dark_red:Orikalkum} : {color_voltage:{var:orikalkum_density}} : {color_amount:{var:orikalkum_max_dr} {L}/s} : {color_mechanic:x(1.0-{var:orikalkum_max_multiplier})} all other bonuses
{hr}
If {gold:Force}, {blue:Runite}, and {dark_purple:Celestial Tungsten} plasmas are supplied together:
Outputs {dark_aqua:{var:residue_output_amount}/{var:residue_divisor}th} of the total plasma burned as {dark_aqua:Collision Residue}
{hr}
