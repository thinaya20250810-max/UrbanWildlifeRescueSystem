package rescue.model;

// Cannot create Animal objects directly

// Uses polymorphism to call the correct subclass methods

public abstract class Animal {

    private final String animalType;
    // Bird, Mammal and Reptile inherit this class.
    protected Animal(String animalType) {
        this.animalType = animalType;
    }

    public String getAnimalType() {
        return animalType;
    }

    public abstract int getUrgencyWeight();

    // The rescue skill a team needs to handle this kind of animal
    public abstract String getRequiredSkill();

    @Override
    public String toString() {
        return animalType;
    }
}