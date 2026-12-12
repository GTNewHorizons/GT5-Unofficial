Сжигает определённые виды плазмы для выработки энергии
{hr}
Задайте в контроллере {color_name:скорость расхода плазмы} в пределах максимума для каждого вида. Плазма расходуется в начале каждого {color_amount:цикла}
Задайте {color_name:коэффициент масштабирования}, чтобы пропорционально увеличить {color_amount:длительность цикла} и {color_amount:объём расхода}
У каждого вида плазмы своя {color_voltage:энергетическая плотность ({EU}/{L})}, и каждый даёт {color_name:бонусы} всем сжигаемым видам плазмы
{hr}
Бонусы {gold:Силы}, {blue:рунита} и {dark_purple:небесного вольфрама} зависят от {color_amount:скорости расхода}: {color_mechanic:итоговый бонус =} {white:базовый бонус × (текущая скорость / максимальная)}
{color_amount:{var:force_max_dr} {L}/с} {gold:Силы} : {color_voltage:{var:force_density}} : {color_mechanic:+{var:force_max_boost}%} {EU}/{L}
{color_amount:{var:runite_max_dr} {L}/с} {blue:рунита} : {color_voltage:{var:runite_density}} : {color_mechanic:{var:runite_max_boost}%} шанс не израсходовать плазму
{color_amount:{var:celestial_max_dr} {L}/с} {dark_purple:небесного вольфрама} : {color_voltage:{var:celestial_density}} : {color_mechanic:+{var:celestial_max_boost}%} {EU}/{L}, {color_mechanic:+{var:celestial_max_boost}%} к шансу не израсходовать плазму
{color_amount:{var:orikalkum_max_dr} {L}/с} {dark_red:орихалка} : {color_voltage:{var:orikalkum_density}} : {color_mechanic:множитель бонуса =} {white:max(1, {var:orikalkum_max_multiplier} × текущая скорость / максимальная)}
{hr}
При подаче плазмы {gold:Силы}, {blue:рунита} и {dark_purple:небесного вольфрама}:
Периодически выдаёт {dark_aqua:остаток столкновения} в количестве {var:residue_output_amount} {L} на каждые {var:residue_divisor} {L} сожжённой плазмы
{color_note:Израсходованная плазма не возвращается в виде расплава}
{hr}
