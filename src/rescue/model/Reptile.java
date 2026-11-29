package rescue.model;

/** A reptile (for example a snake, monitor lizard or turtle). */
public class Reptile extends Animal {

    public Reptile() {
        super("reptile");
    }

    @Override
    public int getUrgencyWeight() {
        return 3;
    }

    @Override
    public String getRequiredSkill() {
        return "reptile handling";
    }
}