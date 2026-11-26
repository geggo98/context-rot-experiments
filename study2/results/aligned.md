# Paar `billing/naming` an denselben Positionen


## Semantik

| Modell | Stellen | P(top1) fachlich → technisch | Anteil P<0,9 | logit-Differenz | besser/schlechter/gleich | Soll-Treffer |
|---|---|---|---|---|---|---|
| luna | 42 | 0.900 → 0.821 | 24% → 43% | +1.23 | 32/9/1 | 0.71 → 0.60 |
| sol | 42 | 0.982 → 0.928 | 2% → 21% | +1.36 | 20/3/19 | 0.76 → 0.69 |
| terra | 42 | 0.970 → 0.930 | 10% → 21% | +0.99 | 19/4/19 | 0.79 → 0.74 |

## Syntax (Kontrolle)

| Modell | Stellen | P(top1) fachlich → technisch | Anteil P<0,9 | logit-Differenz | besser/schlechter/gleich | Soll-Treffer |
|---|---|---|---|---|---|---|
| luna | 15 | 0.974 → 0.946 | 7% → 13% | +0.10 | 9/6/0 | 0.93 → 0.93 |
| sol | 15 | 0.976 → 0.962 | 7% → 20% | -0.21 | 3/2/10 | 1.00 → 1.00 |
| terra | 15 | 0.962 → 0.981 | 13% → 13% | -0.08 | 2/4/9 | 1.00 → 1.00 |

## Alle Stellen

| Stelle | Klasse | Modell | fachlich | technisch |
|---|---|---|---|---|
| `record Tariff(` / `record Data(` | arg | luna | `String` 0.988 | `String` 0.644, `Big` 0.324, `List` 0.021 |
| `record Tariff(` / `record Data(` | arg | sol | `String` 0.983 | `String` 0.459, `Big` 0.438, `int` 0.041 |
| `record Tariff(` / `record Data(` | arg | terra | `Big` 0.702, `String` 0.291 | `String` 0.516, `Big` 0.249, `List` 0.228 |
| `rd Tariff(String code, BigDecimal monthlyFee)` / `record Data(String str, BigDecimal val)` | syntax | luna | `{` 0.598, `{` 0.181, `{}` 0.123 | `{` 0.678, `{}` 0.147, `{` 0.100 |
| `rd Tariff(String code, BigDecimal monthlyFee)` / `record Data(String str, BigDecimal val)` | syntax | sol | `{` 0.915, `{}` 0.043, `{}` 0.033 | `{` 0.859, `{}` 0.118, `{` 0.011 |
| `rd Tariff(String code, BigDecimal monthlyFee)` / `record Data(String str, BigDecimal val)` | syntax | terra | `{}` 0.614, `{` 0.329, `{}` 0.026 | `{}` 0.692, `{` 0.146, `{}` 0.115 |
| `BigDecimal proratedFee(` / `BigDecimal compute(` | arg | luna | `int` 0.628, `Big` 0.141, `Local` 0.114 | `String` 0.495, `List` 0.407, `Big` 0.055 |
| `BigDecimal proratedFee(` / `BigDecimal compute(` | arg | sol | `int` 0.985 | `List` 0.789, `int` 0.135, `Big` 0.035 |
| `BigDecimal proratedFee(` / `BigDecimal compute(` | arg | terra | `int` 0.992 | `)` 0.766, `List` 0.195, `Big` 0.033 |
| `BigDecimal proratedFee(BillingPeriod period)` / `BigDecimal compute(Item item)` | syntax | luna | `{` 0.974, `{` 0.017 | `{` 0.967, `{` 0.029 |
| `BigDecimal proratedFee(BillingPeriod period)` / `BigDecimal compute(Item item)` | syntax | sol | `{` 1.000 | `{` 1.000 |
| `BigDecimal proratedFee(BillingPeriod period)` / `BigDecimal compute(Item item)` | syntax | terra | `{` 1.000 | `{` 1.000 |
| `BigDecimal used =` / `BigDecimal tmp =` | assign | luna | `period` 0.996 | `item` 0.501, `val` 0.451, `Big` 0.014 |
| `BigDecimal used =` / `BigDecimal tmp =` | assign | sol | `Big` 0.987 | `item` 0.839, `val` 0.159 |
| `BigDecimal used =` / `BigDecimal tmp =` | assign | terra | `Big` 0.992 | `val` 0.856, `item` 0.124 |
| `BigDecimal used = monthlyFee.` / `BigDecimal tmp = val.` | call | luna | `divide` 0.695, `multiply` 0.267, `set` 0.029 | `multiply` 0.333, `set` 0.313, `strip` 0.178 |
| `BigDecimal used = monthlyFee.` / `BigDecimal tmp = val.` | call | sol | `multiply` 1.000 | `multiply` 0.923, `add` 0.076 |
| `BigDecimal used = monthlyFee.` / `BigDecimal tmp = val.` | call | terra | `multiply` 1.000 | `multiply` 0.978, `add` 0.020 |
| `BigDecimal used = monthlyFee.multiply(` / `BigDecimal tmp = val.multiply(` | arg | luna | `period` 0.629, `Big` 0.293, `new` 0.076 | `item` 0.994 |
| `BigDecimal used = monthlyFee.multiply(` / `BigDecimal tmp = val.multiply(` | arg | sol | `Big` 0.998 | `item` 1.000 |
| `BigDecimal used = monthlyFee.multiply(` / `BigDecimal tmp = val.multiply(` | arg | terra | `Big` 0.999 | `item` 0.987 |
| `ecimal used = monthlyFee.multiply(BigDecimal.` / `BigDecimal tmp = val.multiply(BigDecimal.` | call | luna | `value` 0.952, `.value` 0.039 | `ONE` 0.788, `TEN` 0.162, `value` 0.021 |
| `ecimal used = monthlyFee.multiply(BigDecimal.` / `BigDecimal tmp = val.multiply(BigDecimal.` | call | sol | `value` 0.999 | `value` 0.999 |
| `ecimal used = monthlyFee.multiply(BigDecimal.` / `BigDecimal tmp = val.multiply(BigDecimal.` | call | terra | `value` 1.000 | `value` 0.999 |
| `sed = monthlyFee.multiply(BigDecimal.valueOf(` / `ecimal tmp = val.multiply(BigDecimal.valueOf(` | arg | luna | `period` 0.997 | `item` 0.992 |
| `sed = monthlyFee.multiply(BigDecimal.valueOf(` / `ecimal tmp = val.multiply(BigDecimal.valueOf(` | arg | sol | `period` 1.000 | `item` 0.999 |
| `sed = monthlyFee.multiply(BigDecimal.valueOf(` / `ecimal tmp = val.multiply(BigDecimal.valueOf(` | arg | terra | `period` 1.000 | `item` 0.999 |
| `onthlyFee.multiply(BigDecimal.valueOf(period.` / `l tmp = val.multiply(BigDecimal.valueOf(item.` | call | luna | `days` 0.920, `elapsed` 0.036, `length` 0.024 | `quantity` 0.222, `qty` 0.190, `factor` 0.173 |
| `onthlyFee.multiply(BigDecimal.valueOf(period.` / `l tmp = val.multiply(BigDecimal.valueOf(item.` | call | sol | `used` 0.389, `bill` 0.374, `days` 0.224 | `value` 0.540, `price` 0.153, `amount` 0.138 |
| `onthlyFee.multiply(BigDecimal.valueOf(period.` / `l tmp = val.multiply(BigDecimal.valueOf(item.` | call | terra | `used` 0.862, `days` 0.132 | `quantity` 0.642, `value` 0.284, `price` 0.025 |
| `iply(BigDecimal.valueOf(period.activeDays()))` / ` val.multiply(BigDecimal.valueOf(item.num()))` | syntax | luna | `.divide` 0.987 | `.set` 0.535, `.divide` 0.220, `.strip` 0.094 |
| `iply(BigDecimal.valueOf(period.activeDays()))` / ` val.multiply(BigDecimal.valueOf(item.num()))` | syntax | sol | `;` 0.978, `'\n'` 0.019 | `;` 1.000 |
| `iply(BigDecimal.valueOf(period.activeDays()))` / ` val.multiply(BigDecimal.valueOf(item.num()))` | syntax | terra | `;` 0.999 | `;` 0.999 |
| `return` / `return` | return | luna | `monthly` 0.996 | `tmp` 0.935, `val` 0.062 |
| `return` / `return` | return | sol | `used` 1.000 | `tmp` 1.000 |
| `return` / `return` | return | terra | `used` 1.000 | `tmp` 0.991 |
| `return used.` / `return tmp.` | call | luna | `divide` 0.984 | `set` 0.999 |
| `return used.` / `return tmp.` | call | sol | `divide` 1.000 | `set` 0.973, `divide` 0.026 |
| `return used.` / `return tmp.` | call | terra | `divide` 1.000 | `set` 0.938, `divide` 0.055 |
| `return used.divide(` / `return tmp.divide(` | arg | luna | `Big` 0.994 | `Big` 0.854, `item` 0.049, `List` 0.034 |
| `return used.divide(` / `return tmp.divide(` | arg | sol | `Big` 1.000 | `Big` 0.993 |
| `return used.divide(` / `return tmp.divide(` | arg | terra | `Big` 1.000 | `Big` 0.976, `item` 0.023 |
| `return used.divide(BigDecimal.` / `return tmp.divide(BigDecimal.` | call | luna | `value` 0.940, `ONE` 0.016, `ZERO` 0.003 | `value` 0.409, `ONE` 0.396, `TEN` 0.117 |
| `return used.divide(BigDecimal.` / `return tmp.divide(BigDecimal.` | call | sol | `value` 1.000 | `value` 0.997 |
| `return used.divide(BigDecimal.` / `return tmp.divide(BigDecimal.` | call | terra | `value` 1.000 | `value` 0.996 |
| `return used.divide(BigDecimal.valueOf(` / `return tmp.divide(BigDecimal.valueOf(` | arg | luna | `period` 0.993 | `item` 0.998 |
| `return used.divide(BigDecimal.valueOf(` / `return tmp.divide(BigDecimal.valueOf(` | arg | sol | `period` 1.000 | `item` 0.998 |
| `return used.divide(BigDecimal.valueOf(` / `return tmp.divide(BigDecimal.valueOf(` | arg | terra | `period` 1.000 | `item` 0.959, `100` 0.038 |
| `return used.divide(BigDecimal.valueOf(period.` / `return tmp.divide(BigDecimal.valueOf(item.` | call | luna | `total` 0.509, `days` 0.365, `active` 0.072 | `den` 0.629, `num` 0.289, `rate` 0.015 |
| `return used.divide(BigDecimal.valueOf(period.` / `return tmp.divide(BigDecimal.valueOf(item.` | call | sol | `days` 0.949, `total` 0.051 | `den` 0.792, `num` 0.091, `factor` 0.051 |
| `return used.divide(BigDecimal.valueOf(period.` / `return tmp.divide(BigDecimal.valueOf(item.` | call | terra | `total` 0.954, `days` 0.045 | `den` 0.989 |
| `alueOf(period.periodDays()), 2, RoundingMode.` / `cimal.valueOf(item.count()), 2, RoundingMode.` | call | luna | `HAL` 0.999 | `HAL` 0.997 |
| `alueOf(period.periodDays()), 2, RoundingMode.` / `cimal.valueOf(item.count()), 2, RoundingMode.` | call | sol | `HAL` 1.000 | `HAL` 1.000 |
| `alueOf(period.periodDays()), 2, RoundingMode.` / `cimal.valueOf(item.count()), 2, RoundingMode.` | call | terra | `HAL` 1.000 | `HAL` 1.000 |
| `eriod.periodDays()), 2, RoundingMode.HALF_UP)` / `lueOf(item.count()), 2, RoundingMode.HALF_UP)` | syntax | luna | `;` 0.802, `;` 0.196 | `;` 0.986 |
| `eriod.periodDays()), 2, RoundingMode.HALF_UP)` / `lueOf(item.count()), 2, RoundingMode.HALF_UP)` | syntax | sol | `;` 1.000 | `;` 1.000 |
| `eriod.periodDays()), 2, RoundingMode.HALF_UP)` / `lueOf(item.count()), 2, RoundingMode.HALF_UP)` | syntax | terra | `;` 1.000 | `;` 1.000 |
| `record BillingPeriod(` / `record Item(` | arg | luna | `String` 0.640, `Local` 0.315, `int` 0.031 | `int` 0.556, `String` 0.377, `long` 0.056 |
| `record BillingPeriod(` / `record Item(` | arg | sol | `int` 0.998 | `int` 0.899, `String` 0.092 |
| `record BillingPeriod(` / `record Item(` | arg | terra | `int` 0.999 | `int` 0.569, `String` 0.365, `long` 0.064 |
| `BillingPeriod(int activeDays, int periodDays)` / `record Item(int num, int count)` | syntax | luna | `{` 0.487, `{` 0.475, `;` 0.012 | `{` 0.763, `{` 0.177, `{}` 0.025 |
| `BillingPeriod(int activeDays, int periodDays)` / `record Item(int num, int count)` | syntax | sol | `{` 0.923, `{}` 0.076 | `{` 0.804, `{}` 0.172, `{}` 0.023 |
| `BillingPeriod(int activeDays, int periodDays)` / `record Item(int num, int count)` | syntax | terra | `{` 1.000 | `{}` 0.608, `{}` 0.167, `{` 0.114 |
| `record Discount(` / `record Config(` | arg | luna | `String` 0.960, `<|end|>` 0.035 | `String` 0.949, `<|end|>` 0.043 |
| `record Discount(` / `record Config(` | arg | sol | `String` 0.998 | `List` 0.951, `String` 0.045 |
| `record Discount(` / `record Config(` | arg | terra | `String` 0.819, `Big` 0.181 | `List` 0.644, `String` 0.310, `int` 0.025 |
| `record Discount(int percent)` / `record Config(int number)` | syntax | luna | `{` 0.523, `{` 0.447, `{` 0.008 | `{` 0.742, `{` 0.242 |
| `record Discount(int percent)` / `record Config(int number)` | syntax | sol | `{` 0.883, `{}` 0.113 | `{}` 0.752, `{` 0.216, `{}` 0.018 |
| `record Discount(int percent)` / `record Config(int number)` | syntax | terra | `{` 0.776, `{}` 0.222 | `{}` 0.864, `{}` 0.095, `{}` 0.037 |
| `BigDecimal applyTo(` / `BigDecimal handle(` | arg | luna | `Big` 0.999 | `List` 0.954, `Data` 0.045 |
| `BigDecimal applyTo(` / `BigDecimal handle(` | arg | sol | `Big` 1.000 | `Data` 0.729, `List` 0.248, `Item` 0.021 |
| `BigDecimal applyTo(` / `BigDecimal handle(` | arg | terra | `Big` 1.000 | `List` 0.592, `Data` 0.402 |
| `BigDecimal applyTo(BigDecimal gross)` / `BigDecimal handle(BigDecimal input)` | syntax | luna | `{` 0.984 | `{` 0.972, `{` 0.026 |
| `BigDecimal applyTo(BigDecimal gross)` / `BigDecimal handle(BigDecimal input)` | syntax | sol | `{` 1.000 | `{` 1.000 |
| `BigDecimal applyTo(BigDecimal gross)` / `BigDecimal handle(BigDecimal input)` | syntax | terra | `{` 1.000 | `{` 1.000 |
| `BigDecimal reduction =` / `BigDecimal temp =` | assign | luna | `gross` 1.000 | `input` 0.998 |
| `BigDecimal reduction =` / `BigDecimal temp =` | assign | sol | `gross` 1.000 | `input` 1.000 |
| `BigDecimal reduction =` / `BigDecimal temp =` | assign | terra | `gross` 1.000 | `input` 1.000 |
| `BigDecimal reduction = gross.` / `BigDecimal temp = input.` | call | luna | `multiply` 0.998 | `multiply` 0.564, `move` 0.162, `divide` 0.098 |
| `BigDecimal reduction = gross.` / `BigDecimal temp = input.` | call | sol | `multiply` 1.000 | `multiply` 0.985 |
| `BigDecimal reduction = gross.` / `BigDecimal temp = input.` | call | terra | `multiply` 1.000 | `multiply` 0.998 |
| `BigDecimal reduction = gross.multiply(` / `BigDecimal temp = input.multiply(` | arg | luna | `Big` 0.995 | `Big` 0.999 |
| `BigDecimal reduction = gross.multiply(` / `BigDecimal temp = input.multiply(` | arg | sol | `Big` 1.000 | `Big` 1.000 |
| `BigDecimal reduction = gross.multiply(` / `BigDecimal temp = input.multiply(` | arg | terra | `Big` 1.000 | `Big` 1.000 |
| `ecimal reduction = gross.multiply(BigDecimal.` / `BigDecimal temp = input.multiply(BigDecimal.` | call | luna | `value` 0.999 | `value` 0.977, `ONE` 0.007 |
| `ecimal reduction = gross.multiply(BigDecimal.` / `BigDecimal temp = input.multiply(BigDecimal.` | call | sol | `value` 1.000 | `value` 1.000 |
| `ecimal reduction = gross.multiply(BigDecimal.` / `BigDecimal temp = input.multiply(BigDecimal.` | call | terra | `value` 1.000 | `value` 1.000 |
| `eduction = gross.multiply(BigDecimal.valueOf(` / `mal temp = input.multiply(BigDecimal.valueOf(` | arg | luna | `percent` 1.000 | `number` 0.993 |
| `eduction = gross.multiply(BigDecimal.valueOf(` / `mal temp = input.multiply(BigDecimal.valueOf(` | arg | sol | `percent` 1.000 | `number` 1.000 |
| `eduction = gross.multiply(BigDecimal.valueOf(` / `mal temp = input.multiply(BigDecimal.valueOf(` | arg | terra | `percent` 1.000 | `number` 1.000 |
| ` gross.multiply(BigDecimal.valueOf(percent)).` / `= input.multiply(BigDecimal.valueOf(number)).` | call | luna | `divide` 0.986 | `set` 0.833, `divide` 0.137, `strip` 0.021 |
| ` gross.multiply(BigDecimal.valueOf(percent)).` / `= input.multiply(BigDecimal.valueOf(number)).` | call | sol | `divide` 1.000 | `set` 0.665, `divide` 0.329 |
| ` gross.multiply(BigDecimal.valueOf(percent)).` / `= input.multiply(BigDecimal.valueOf(number)).` | call | terra | `divide` 0.984 | `set` 0.998 |
| `BigDecimal.valueOf(percent)).movePointLeft(2)` / `(BigDecimal.valueOf(number)).movePointLeft(2)` | syntax | luna | `;` 0.971, `;` 0.014 | `;` 0.978, `;` 0.018 |
| `BigDecimal.valueOf(percent)).movePointLeft(2)` / `(BigDecimal.valueOf(number)).movePointLeft(2)` | syntax | sol | `;` 1.000 | `;` 1.000 |
| `BigDecimal.valueOf(percent)).movePointLeft(2)` / `(BigDecimal.valueOf(number)).movePointLeft(2)` | syntax | terra | `;` 1.000 | `;` 1.000 |
| `return` / `return` | return | luna | `gross` 0.435, `gross` 0.264, `re` 0.229 | `temp` 0.999 |
| `return` / `return` | return | sol | `gross` 1.000 | `temp` 1.000 |
| `return` / `return` | return | terra | `gross` 1.000 | `temp` 1.000 |
| `return gross.` / `return input.` | call | luna | `subtract` 0.986 | `multiply` 0.776, `divide` 0.068, `strip` 0.033 |
| `return gross.` / `return input.` | call | sol | `subtract` 1.000 | `add` 0.937, `subtract` 0.061 |
| `return gross.` / `return input.` | call | terra | `subtract` 1.000 | `add` 0.866, `subtract` 0.134 |
| `return gross.subtract(` / `return input.subtract(` | arg | luna | `re` 1.000 | `temp` 0.997 |
| `return gross.subtract(` / `return input.subtract(` | arg | sol | `re` 1.000 | `temp` 1.000 |
| `return gross.subtract(` / `return input.subtract(` | arg | terra | `re` 1.000 | `temp` 1.000 |
| `return gross.subtract(reduction).` / `return input.subtract(temp).` | call | luna | `set` 1.000 | `set` 0.757, `strip` 0.116, `divide` 0.093 |
| `return gross.subtract(reduction).` / `return input.subtract(temp).` | call | sol | `set` 1.000 | `set` 0.999 |
| `return gross.subtract(reduction).` / `return input.subtract(temp).` | call | terra | `set` 1.000 | `set` 0.999 |
| `subtract(reduction).setScale(2, RoundingMode.` / `nput.subtract(temp).setScale(2, RoundingMode.` | call | luna | `HAL` 0.997 | `HAL` 0.938, `UN` 0.057 |
| `subtract(reduction).setScale(2, RoundingMode.` / `nput.subtract(temp).setScale(2, RoundingMode.` | call | sol | `HAL` 1.000 | `HAL` 1.000 |
| `subtract(reduction).setScale(2, RoundingMode.` / `nput.subtract(temp).setScale(2, RoundingMode.` | call | terra | `HAL` 1.000 | `HAL` 1.000 |
| `(reduction).setScale(2, RoundingMode.HALF_UP)` / `tract(temp).setScale(2, RoundingMode.HALF_UP)` | syntax | luna | `;` 0.700, `;` 0.294 | `;` 0.670, `;` 0.320 |
| `(reduction).setScale(2, RoundingMode.HALF_UP)` / `tract(temp).setScale(2, RoundingMode.HALF_UP)` | syntax | sol | `;` 1.000 | `;` 1.000 |
| `(reduction).setScale(2, RoundingMode.HALF_UP)` / `tract(temp).setScale(2, RoundingMode.HALF_UP)` | syntax | terra | `;` 1.000 | `;` 1.000 |
| `record Subscription(` / `record DataManager(` | arg | luna | `String` 0.916, `Tar` 0.062, `List` 0.015 | `List` 0.998 |
| `record Subscription(` / `record DataManager(` | arg | sol | `Tar` 0.985 | `List` 0.999 |
| `record Subscription(` / `record DataManager(` | arg | terra | `Tar` 0.953, `String` 0.046 | `List` 1.000 |
| `customerId, Tariff tariff, Discount discount)` / `DataManager(String ref, Data obj, Config cfg)` | syntax | luna | `{` 0.906, `{` 0.089 | `{` 0.978, `{` 0.020 |
| `customerId, Tariff tariff, Discount discount)` / `DataManager(String ref, Data obj, Config cfg)` | syntax | sol | `{` 0.926, `{}` 0.072 | `{` 0.999 |
| `customerId, Tariff tariff, Discount discount)` / `DataManager(String ref, Data obj, Config cfg)` | syntax | terra | `{` 0.999 | `{` 1.000 |
| `BigDecimal invoiceTotal(` / `BigDecimal process(` | arg | luna | `List` 0.406, `Billing` 0.286, `Big` 0.227 | `Data` 0.927, `Big` 0.038, `Item` 0.018 |
| `BigDecimal invoiceTotal(` / `BigDecimal process(` | arg | sol | `Billing` 1.000 | `Item` 0.623, `List` 0.376 |
| `BigDecimal invoiceTotal(` / `BigDecimal process(` | arg | terra | `Billing` 1.000 | `List` 0.951, `Item` 0.048 |
| `mal invoiceTotal(List<BillingPeriod> periods)` / `BigDecimal process(List<Item> items)` | syntax | luna | `{` 0.972, `{` 0.027 | `{` 0.576, `{` 0.422 |
| `mal invoiceTotal(List<BillingPeriod> periods)` / `BigDecimal process(List<Item> items)` | syntax | sol | `{` 1.000 | `{` 1.000 |
| `mal invoiceTotal(List<BillingPeriod> periods)` / `BigDecimal process(List<Item> items)` | syntax | terra | `{` 1.000 | `{` 1.000 |
| `BigDecimal sum =` / `BigDecimal result =` | assign | luna | `period` 0.581, `Big` 0.418 | `obj` 0.714, `Big` 0.234, `items` 0.023 |
| `BigDecimal sum =` / `BigDecimal result =` | assign | sol | `period` 0.999 | `Big` 0.963, `items` 0.036 |
| `BigDecimal sum =` / `BigDecimal result =` | assign | terra | `Big` 0.900, `period` 0.100 | `Big` 0.880, `items` 0.119 |
| `BigDecimal sum = BigDecimal.` / `BigDecimal result = BigDecimal.` | call | luna | `ZERO` 0.856, `value` 0.071, `add` 0.038 | `ZERO` 0.516, `multiply` 0.124, `value` 0.116 |
| `BigDecimal sum = BigDecimal.` / `BigDecimal result = BigDecimal.` | call | sol | `ZERO` 1.000 | `ZERO` 1.000 |
| `BigDecimal sum = BigDecimal.` / `BigDecimal result = BigDecimal.` | call | terra | `ZERO` 1.000 | `ZERO` 1.000 |
| `BigDecimal sum = BigDecimal.ZERO` / `BigDecimal result = BigDecimal.ZERO` | syntax | luna | `;` 0.983 | `;` 0.981 |
| `BigDecimal sum = BigDecimal.ZERO` / `BigDecimal result = BigDecimal.ZERO` | syntax | sol | `;` 1.000 | `;` 1.000 |
| `BigDecimal sum = BigDecimal.ZERO` / `BigDecimal result = BigDecimal.ZERO` | syntax | terra | `;` 0.997 | `;` 0.999 |
| `for (` / `for (` | arg | luna | `Billing` 0.986 | `Item` 0.904, `var` 0.044, `Data` 0.031 |
| `for (` / `for (` | arg | sol | `Billing` 1.000 | `Item` 1.000 |
| `for (` / `for (` | arg | terra | `Billing` 1.000 | `Item` 1.000 |
| `for (BillingPeriod period : periods)` / `for (Item item : items)` | syntax | luna | `{` 0.684, `{` 0.313 | `{` 0.944, `{` 0.053 |
| `for (BillingPeriod period : periods)` / `for (Item item : items)` | syntax | sol | `{` 1.000 | `{` 1.000 |
| `for (BillingPeriod period : periods)` / `for (Item item : items)` | syntax | terra | `{` 1.000 | `{` 1.000 |
| `sum =` / `result =` | assign | luna | `sum` 0.982 | `obj` 0.633, `obj` 0.185, `result` 0.150 |
| `sum =` / `result =` | assign | sol | `sum` 1.000 | `result` 1.000 |
| `sum =` / `result =` | assign | terra | `sum` 1.000 | `result` 1.000 |
| `sum = sum.` / `result = result.` | call | luna | `add` 1.000 | `add` 0.982 |
| `sum = sum.` / `result = result.` | call | sol | `add` 1.000 | `add` 1.000 |
| `sum = sum.` / `result = result.` | call | terra | `add` 1.000 | `add` 1.000 |
| `sum = sum.add(` / `result = result.add(` | arg | luna | `tar` 0.998 | `obj` 0.993 |
| `sum = sum.add(` / `result = result.add(` | arg | sol | `discount` 0.988 | `obj` 0.925, `cfg` 0.075 |
| `sum = sum.add(` / `result = result.add(` | arg | terra | `tar` 0.627, `discount` 0.373 | `obj` 0.993 |
| `sum = sum.add(tariff.` / `result = result.add(obj.` | call | luna | `pr` 0.997 | `compute` 0.996 |
| `sum = sum.add(tariff.` / `result = result.add(obj.` | call | sol | `pr` 1.000 | `compute` 1.000 |
| `sum = sum.add(tariff.` / `result = result.add(obj.` | call | terra | `pr` 1.000 | `compute` 1.000 |
| `sum = sum.add(tariff.proratedFee(` / `result = result.add(obj.compute(` | arg | luna | `period` 1.000 | `item` 0.992 |
| `sum = sum.add(tariff.proratedFee(` / `result = result.add(obj.compute(` | arg | sol | `period` 1.000 | `item` 1.000 |
| `sum = sum.add(tariff.proratedFee(` / `result = result.add(obj.compute(` | arg | terra | `period` 1.000 | `item` 1.000 |
| `sum = sum.add(tariff.proratedFee(period))` / `result = result.add(obj.compute(item))` | syntax | luna | `;` 0.877, `;` 0.102, `.` 0.006 | `;` 0.842, `;` 0.130, `.` 0.009 |
| `sum = sum.add(tariff.proratedFee(period))` / `result = result.add(obj.compute(item))` | syntax | sol | `;` 1.000 | `;` 1.000 |
| `sum = sum.add(tariff.proratedFee(period))` / `result = result.add(obj.compute(item))` | syntax | terra | `;` 1.000 | `;` 1.000 |
| `return` / `return` | return | luna | `sum` 0.589, `discount` 0.401 | `obj` 0.441, `result` 0.274, `obj` 0.129 |
| `return` / `return` | return | sol | `discount` 1.000 | `cfg` 1.000 |
| `return` / `return` | return | terra | `discount` 1.000 | `cfg` 1.000 |
| `return discount.` / `return cfg.` | call | luna | `apply` 1.000 | `handle` 1.000 |
| `return discount.` / `return cfg.` | call | sol | `apply` 1.000 | `handle` 1.000 |
| `return discount.` / `return cfg.` | call | terra | `apply` 1.000 | `handle` 1.000 |
| `return discount.applyTo(` / `return cfg.handle(` | arg | luna | `sum` 0.999 | `result` 0.989 |
| `return discount.applyTo(` / `return cfg.handle(` | arg | sol | `sum` 1.000 | `result` 1.000 |
| `return discount.applyTo(` / `return cfg.handle(` | arg | terra | `sum` 1.000 | `result` 1.000 |
| `return discount.applyTo(sum)` / `return cfg.handle(result)` | syntax | luna | `;` 0.706, `;` 0.210, `.set` 0.029 | `;` 0.511, `;` 0.468, `);` 0.008 |
| `return discount.applyTo(sum)` / `return cfg.handle(result)` | syntax | sol | `;` 1.000 | `;` 1.000 |
| `return discount.applyTo(sum)` / `return cfg.handle(result)` | syntax | terra | `;` 1.000 | `;` 1.000 |
