package com.eyatrooz.watch_store.product.enums;

public enum Gender {
    MALE,
    FEMALE;

    // Turns a search word like "men" or "women" into a gender, or null if it is not one
    public static Gender fromWord(String word){
        return switch (word.toLowerCase()){
            case "men", "man", "male", "mens", "men's" -> MALE;
            case "women", "woman", "lady", "ladies", "female" -> FEMALE;
            default -> null;
        };
    }
}
