package io.huntbox;

public class Box {

    private final String uuid;
    private final String name;

    public Box(String uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public String uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }

}