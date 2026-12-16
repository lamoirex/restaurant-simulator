package restaurant.model;

public enum Dish {
    PIZZA(5000, EquipmentType.OVEN),
    PASTA(3000, EquipmentType.STOVE),
    SOUP(4000, EquipmentType.STOVE),
    STEAK(6000, EquipmentType.GRILL),
    BURGER(3500, EquipmentType.GRILL),
    LASAGNA(4500, EquipmentType.OVEN);

    private final long cookingTimeMs;
    private final EquipmentType equipmentType;

    Dish(long cookingTimeMs, EquipmentType equipmentType) {
        this.cookingTimeMs = cookingTimeMs;
        this.equipmentType = equipmentType;
    }

    public long getCookingTimeMs() {
        return cookingTimeMs;
    }

    public EquipmentType getEquipmentType() {
        return equipmentType;
    }
}
