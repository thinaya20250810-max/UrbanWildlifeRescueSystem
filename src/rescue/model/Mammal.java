package rescue.model;

/** A mammal (for example a dog, cat, squirrel or monkey). */
public class Mammal extends Animal {

    public Mammal() {
        super("mammal");
    }

    @Override
    public int getUrgencyWeight() {
        return 4;
    }

    @Override
    public String getRequiredSkill() {
        return "mammal handling";
    }
}