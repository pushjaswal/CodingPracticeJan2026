package org.example.openai.cleanup.practice.monsterbattle;

import java.util.ArrayList;
import java.util.List;

public class Battle {


    public BattleOutcome fight(Team team1, Team team2) {
        List<String> log = new ArrayList<>();

        boolean team1Turn = true;

        while (getFirstAlive(team1) != null && getFirstAlive(team2) != null) {
            Monster defender;
            AttackChoice choice;
            Team attackingTeam;

            if(team1Turn) {
                defender = getFirstAlive(team2);
                choice = getBestAttacker(team1, defender);
                attackingTeam = team1;
            } else {
                defender = getFirstAlive(team1);
                choice = getBestAttacker(team2, defender);
                attackingTeam = team2;
            }

            Monster attacker = choice.monster;
            int damage = choice.damage;

            log.add(attackingTeam.name + " turn");
            defender.lifePoints -= damage;

            String damageMsg = attacker.name + " attacks " + defender.name + " for " + damage + " damage";

            if(attacker.type != null && attacker.type.equals(defender.weakness)) {
                damageMsg += " (super effective)";
            }
            if(defender.type != null && defender.type.equals(attacker.weakness)) {
                damageMsg += " (not very effective)";
            }
            log.add(damageMsg);

            if(defender.lifePoints <= 0) {
                log.add(defender.name + " is defeated");
            }

            team1Turn = !team1Turn;
        }

        BattleOutcome outcome = new BattleOutcome();
        outcome.log = log;
        outcome.winningTeam = (getFirstAlive(team1) != null) ? team1.name : team2.name;
        log.add(outcome.winningTeam + " wins!");
        return outcome;
    }

    private int calculateDamage(Monster attacker, Monster defender) {
        int damage = attacker.attack;

        if(attacker.type != null && attacker.type.equals(defender.weakness)) {
            damage *= 2;
        }

        if(defender.type != null && defender.type.equals(attacker.weakness)) {
            damage /= 2;
        }
        return damage;
    }

    private Monster getFirstAlive(Team team) {
        for(Monster m: team.getMonsters()) {
            if(m.lifePoints > 0) return m;
        }
        return null;
    }

    private record AttackChoice(Monster monster, int damage){}

    private AttackChoice getBestAttacker(Team team, Monster defender) {
        Monster best = null;
        int maxDamage = -1;
        for(Monster m: team.getMonsters()) {
            if(m.lifePoints > 0) {
                int damage = calculateDamage(m, defender);
                if(damage > maxDamage) {
                    maxDamage = damage;
                    best = m;
                }
            }
        }
        return new AttackChoice(best, maxDamage);
    }

    public static void main(String[] args) {

        // Create monsters
        Monster dog = new Monster("Dog", 3, 2, "Normal", "Fire");      // Dog is weak to Fire
        Monster wolf = new Monster("Wolf", 4, 1, "Fire", "Water");     // Wolf is Fire type, weak to Water
        Monster cat = new Monster("Cat", 3, 3, "Water", "Grass");      // Cat is Water type
        Monster tiger = new Monster("Tiger", 4, 5, "Fire", "Water");   // Tiger is Fire type
        // Create teams
        Team blue = new Team("Blue", List.of(dog, wolf));
        Team red = new Team("Red", List.of(cat, tiger));

        // Battle!
        Battle battle = new Battle();
        BattleOutcome outcome = battle.fight(blue, red);

        // Print log
        for (String line : outcome.log) {
            System.out.println(line);
        }
    }
}