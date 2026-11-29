package rescue.model;

/**
 * Abstract class for every kind of animal that can be reported.
 *
 * ABSTRACTION: Animal cannot be created directly. It only describes what every
 * animal must be able to do. The two abstract methods are implemented by the
 * subclasses Bird, Mammal and Reptile (INHERITANCE).
 *
 * POLYMORPHISM: other classes call getUrgencyWeight() and getRequiredSkill()
 * on an Animal, and Java runs the version that belongs to the real subclass.
 */
public abstract class Animal {

    private final String animalType;

    protected Animal(String animalType) {
        this.animalType = animalType;
    }

    public String getAnimalType() {
        return animalType;
    }

    /** How quickly this kind of animal deteriorates (higher = more urgent). */
    public abstract int getUrgencyWeight();

    /** The rescue skill a team needs to handle this kind of animal. */
    public abstract String getRequiredSkill();

    @Override
    public String toString() {
        return animalType;
    }
}