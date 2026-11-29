package edu.android.experiments.lab3;

import java.util.ArrayList;
import java.util.List;

/** Stable identity stays separate from the visible position in a recycled list. */
final class Animal {
    private static final String[] NAMES = {"Lion", "Tiger", "Monkey", "Dog", "Cat", "Elephant"};
    private static final int[] IMAGES = {
            R.drawable.lion, R.drawable.tiger, R.drawable.monkey,
            R.drawable.dog, R.drawable.cat, R.drawable.elephant
    };
    final long id;
    final String name;
    final int image;

    Animal(long id, String name, int image) {
        this.id = id;
        this.name = name;
        this.image = image;
    }

    static Animal at(int index) {
        int type = index % NAMES.length;
        String suffix = index < NAMES.length ? "" : " #" + (index + 1);
        return new Animal(index, NAMES[type] + suffix, IMAGES[type]);
    }

    static List<Animal> initial() {
        List<Animal> animals = new ArrayList<>();
        for (int i = 0; i < NAMES.length; i++) {
            animals.add(at(i));
        }
        return animals;
    }
}
