package app.swiss.feature.calculators.domain

enum class UnitCategory(val label: String) {
    LENGTH("Length"),
    WEIGHT("Weight"),
    TEMPERATURE("Temperature"),
    DATA("Data (1024)"),
}

enum class UnitDef(
    val category: UnitCategory,
    val symbol: String,
    val label: String,
    val toBaseFactor: Double,
) {
    // Length (base: meter)
    MM(UnitCategory.LENGTH, "mm", "Millimeter", 0.001),
    CM(UnitCategory.LENGTH, "cm", "Centimeter", 0.01),
    M(UnitCategory.LENGTH, "m", "Meter", 1.0),
    KM(UnitCategory.LENGTH, "km", "Kilometer", 1000.0),
    IN(UnitCategory.LENGTH, "in", "Inch", 0.0254),
    FT(UnitCategory.LENGTH, "ft", "Foot", 0.3048),
    YD(UnitCategory.LENGTH, "yd", "Yard", 0.9144),
    MI(UnitCategory.LENGTH, "mi", "Mile", 1609.344),

    // Weight (base: gram)
    MG(UnitCategory.WEIGHT, "mg", "Milligram", 0.001),
    G(UnitCategory.WEIGHT, "g", "Gram", 1.0),
    KG(UnitCategory.WEIGHT, "kg", "Kilogram", 1000.0),
    T(UnitCategory.WEIGHT, "t", "Metric ton", 1_000_000.0),
    OZ(UnitCategory.WEIGHT, "oz", "Ounce", 28.349523125),
    LB(UnitCategory.WEIGHT, "lb", "Pound", 453.59237),

    // Temperature (special-cased)
    C(UnitCategory.TEMPERATURE, "°C", "Celsius", 1.0),
    F(UnitCategory.TEMPERATURE, "°F", "Fahrenheit", 1.0),
    K(UnitCategory.TEMPERATURE, "K", "Kelvin", 1.0),

    // Data (binary 1024, base: byte)
    B(UnitCategory.DATA, "B", "Byte", 1.0),
    KB(UnitCategory.DATA, "KB", "Kilobyte", 1024.0),
    MB(UnitCategory.DATA, "MB", "Megabyte", 1024.0 * 1024.0),
    GB(UnitCategory.DATA, "GB", "Gigabyte", 1024.0 * 1024.0 * 1024.0),
    TB(UnitCategory.DATA, "TB", "Terabyte", 1024.0 * 1024.0 * 1024.0 * 1024.0);

    companion object {
        fun forCategory(category: UnitCategory): List<UnitDef> =
            entries.filter { it.category == category }
    }
}

object Units {

    fun convert(value: Double, from: UnitDef, to: UnitDef): Double {
        require(from.category == to.category) { "Units must belong to the same category" }
        if (from == to) return value
        if (from.category == UnitCategory.TEMPERATURE) {
            val celsius = when (from) {
                UnitDef.C -> value
                UnitDef.F -> (value - 32.0) * 5.0 / 9.0
                UnitDef.K -> value - 273.15
                else -> value
            }
            return when (to) {
                UnitDef.C -> celsius
                UnitDef.F -> celsius * 9.0 / 5.0 + 32.0
                UnitDef.K -> celsius + 273.15
                else -> celsius
            }
        }
        val base = value * from.toBaseFactor
        return base / to.toBaseFactor
    }
}
