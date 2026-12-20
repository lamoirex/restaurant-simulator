package restaurant.model;

public enum Dish {
    PIZZA("Пицца", 5000, EquipmentType.OVEN),
    PASTA("Паста", 3000, EquipmentType.STOVE),
    SOUP("Суп", 4000, EquipmentType.STOVE),
    STEAK("Стейк", 6000, EquipmentType.GRILL),
    BURGER("Бургер", 3500, EquipmentType.GRILL),
    LASAGNA("Лазанья", 4500, EquipmentType.OVEN);

    private final String name;
    private final long cookingTimeMs;
    private final EquipmentType equipmentType;

    Dish(String name, long cookingTimeMs, EquipmentType equipmentType) {
        this.name = name;
        this.cookingTimeMs = cookingTimeMs;
        this.equipmentType = equipmentType;
    }

    public long getCookingTimeMs() {
        return cookingTimeMs;
    }

    public EquipmentType getEquipmentType() {
        return equipmentType;
    }

    @Override
    public String toString() {
        return name;
    }
}
