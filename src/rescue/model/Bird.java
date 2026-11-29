package rescue.model;

/** A bird. Birds are fragile, so they have the highest urgency weight. */
public class Bird extends Animal {

    public Bird() {
        super("bird");
    }

    @Override
    public int getUrgencyWeight() {
        return 5;
    }

    @Override
    public String getRequiredSkill() {
        return "bird handling";
    }
}
