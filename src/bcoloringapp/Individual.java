package bcoloringapp;

import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Représente un chromosome (une solution candidate) dans l'algorithme génétique.
 * Stocke le vecteur de coloration, le score de fitness et le nombre de conflits.
 */
public class Individual implements Comparable<Individual> {
    
    // Générateur d'ID thread-safe pour les exécutions asynchrones
    private static final AtomicInteger ID_GENERATOR = new AtomicInteger(1);

    private final int id;
    private final int[] genes;
    private int conflicts;
    private double fitness;

    /**
     * Constructeur : Génère une solution aléatoire initiale.
     */
    public Individual(int numVertices, int kColors, Random rnd) {
        this.id = ID_GENERATOR.getAndIncrement();
        this.genes = new int[numVertices];
        for (int i = 0; i < numVertices; i++) {
            this.genes[i] = rnd.nextInt(kColors);
        }
        this.conflicts = Integer.MAX_VALUE;
        this.fitness = 0.0;
    }

    /**
     * Constructeur par injection : Crée un individu à partir d'un génome existant (croisement/mutation).
     */
    public Individual(int[] genes) {
        this.id = ID_GENERATOR.getAndIncrement();
        // Utilisation de clone() pour éviter le partage de référence mémoire (Clean Code)
        this.genes = genes.clone(); 
        this.conflicts = Integer.MAX_VALUE;
        this.fitness = 0.0;
    }

    /**
     * Évalue la qualité de la coloration.
     * Calcule le nombre d'arêtes monochromes (conflits) et la fonction de fitness.
     */
    public void evaluate(boolean[][] adjMatrix, int numVertices) {
        int conf = 0;
        for (int i = 0; i < numVertices; i++) {
            for (int j = i + 1; j < numVertices; j++) {
                if (adjMatrix[i][j] && genes[i] == genes[j]) {
                    conf++;
                }
            }
        }
        this.conflicts = conf;
        // Fonction de fitness standard inversement proportionnelle aux conflits
        this.fitness = 1.0 / (1.0 + conf);
    }

    /**
     * Renvoie la représentation textuelle exacte du vecteur demandé : [1, 3, 2...]
     */
    public String toVectorString() {
        return Arrays.toString(genes);
    }

    @Override
    public int compareTo(Individual o) {
        // Tri ascendant par conflits (le meilleur individu a le moins de conflits)
        if (this.conflicts != o.conflicts) {
            return Integer.compare(this.conflicts, o.conflicts);
        }
        // En cas d'égalité sur les conflits, tri décroissant par fitness
        return Double.compare(o.fitness, this.fitness);
    }

    // --- Getters professionnels pour l'encapsulation de l'IHM ---
    public int getId() { return id; }
    public int[] getGenes() { return genes; }
    public int getConflicts() { return conflicts; }
    public double getFitness() { return fitness; }
}
