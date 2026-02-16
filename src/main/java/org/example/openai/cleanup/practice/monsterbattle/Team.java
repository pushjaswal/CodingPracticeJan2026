package org.example.openai.cleanup.practice.monsterbattle;

import java.util.List;

public class Team {
    String name;
    List<Monster> monsters;

    public Team(String name, List<Monster> monsters) {
        this.name = name;
        this.monsters = monsters;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Monster> getMonsters() {
        return monsters;
    }

    public void setMonsters(List<Monster> monsters) {
        this.monsters = monsters;
    }
}