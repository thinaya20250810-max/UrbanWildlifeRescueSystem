package rescue.model;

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