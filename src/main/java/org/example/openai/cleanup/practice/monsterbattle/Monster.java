package org.example.openai.cleanup.practice.monsterbattle;

public class Monster {
    String name;
    int lifePoints;
    int attack;
    String type;
    String weakness;

    public Monster(String name, int lifePoints, int attack, String type, String weakness) {
        this.name = name;
        this.lifePoints = lifePoints;
        this.attack = attack;
        this.type = type;
        this.weakness = weakness;
    }

    public Monster(String name, int lifePoints, int attack) {
        this.name = name;
        this.lifePoints = lifePoints;
        this.attack = attack;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getLifePoints() {
        return lifePoints;
    }

    public void setLifePoints(int lifePoints) {
        this.lifePoints = lifePoints;
    }

    public int getAttack() {
        return attack;
    }

    public void setAttack(int attack) {
        this.attack = attack;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getWeakness() {
        return weakness;
    }

    public void setWeakness(String weakness) {
        this.weakness = weakness;
    }
}
