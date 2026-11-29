package rescue.model;

/**
 * A piece of rescue equipment (for example "climbing equipment" or
 * "animal carrier"). A RescueTeam HAS equipment (aggregation): the equipment
 * object exists on its own and is only gathered together by a team.
 */
public class Equipment {

    private final String equipmentName;

    public Equipment(String equipmentName) {
        if (equipmentName == null || equipmentName.trim().isEmpty()) {
            throw new IllegalArgumentException("Equipment name cannot be empty.");
        }
        this.equipmentName = equipmentName.trim();
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    /** True when this equipment has the given name (ignoring upper/lower case). */
    public boolean hasName(String name) {
        return name != null && equipmentName.equalsIgnoreCase(name.trim());
    }

    @Override
    public String toString() {
        return equipmentName;
    }
}