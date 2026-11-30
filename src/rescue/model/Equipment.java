package rescue.model;

// one piece of gear (aggregation: a team has these)
public class Equipment {

    private final String equipmentName;
    // name can't be empty
    public Equipment(String equipmentName) {
        if (equipmentName == null || equipmentName.trim().isEmpty()) {
            throw new IllegalArgumentException("Equipment name cannot be empty.");
        }
        this.equipmentName = equipmentName.trim();
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    // True when this equipment has the given name (ignoring upper/lower case)
    public boolean hasName(String name) {
        return name != null && equipmentName.equalsIgnoreCase(name.trim());
    }

    @Override
    public String toString() {
        return equipmentName;
    }
}