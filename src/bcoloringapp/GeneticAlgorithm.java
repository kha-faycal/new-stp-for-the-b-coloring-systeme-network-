package bcoloringapp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Implémentation de l'Algorithme Génétique avec adaptation automatique des paramètres.
 * Gère la population d'individus pour résoudre le problème de b-coloration.
 */
public class GeneticAlgorithm {
    private final int numVertices;
    private final int kColors;
    private final int popSize;
    private final int maxGenerations;
    private final boolean[][] adjMatrix;
    private final Random random;
    private final BColoringApp panel;

    // --- Paramètres Dynamiques de l'Algorithme ---
    private double crossoverRate;
    private double mutationRate;
    private int tournamentSize;
    private int elitism; 

    // --- Variables de contrôle pour la stagnation ---
    private int bestSoFarConflicts;
    private int noImproveGens;
    private final double baseMutationRate;
    private final double baseCrossoverRate;

    public GeneticAlgorithm(int numVertices, int kColors, int popSize, double crossoverRate, 
                            double mutationRate, int maxGenerations, boolean[][] adjMatrix, BColoringApp panel) {
        this.numVertices = numVertices;
        this.kColors = kColors;
        this.popSize = popSize;
        this.crossoverRate = crossoverRate;
        this.mutationRate = mutationRate;
        this.baseMutationRate = mutationRate;
        this.baseCrossoverRate = crossoverRate;
        this.maxGenerations = maxGenerations;
        this.adjMatrix = adjMatrix;
        this.panel = panel;
        this.random = new Random();

        this.tournamentSize = 3;
        this.elitism = Math.max(2, popSize / 20);
        this.bestSoFarConflicts = Integer.MAX_VALUE;
        this.noImproveGens = 0;

        adaptParametersBySize();
    }

    /**
     * Ajuste les taux initiaux en fonction de la charge (taille du graphe).
     */
    private void adaptParametersBySize() {
        if (numVertices < 50) {
            this.crossoverRate = Math.max(0.75, baseCrossoverRate);
            this.mutationRate = Math.max(0.01, baseMutationRate * 0.8);
            this.tournamentSize = 5;
            this.elitism = Math.max(3, popSize / 10);
        } else if (numVertices <= 200) {
            this.crossoverRate = baseCrossoverRate;
            this.mutationRate = Math.max(0.02, baseMutationRate);
            this.tournamentSize = 3;
            this.elitism = Math.max(2, popSize / 20);
        } else {
            this.crossoverRate = Math.min(0.85, baseCrossoverRate * 0.9);
            this.mutationRate = Math.max(0.03, baseMutationRate * 1.5);
            this.tournamentSize = 2;
            this.elitism = Math.max(1, popSize / 50);
        }
    }

    /**
     * Calcule la moyenne des conflits au sein de la population (Correction : .getConflicts()).
     */
    private double averageConflicts(List<Individual> pop) {
        int total = 0;
        for (Individual ind : pop) {
            total += ind.getConflicts();
        }
        return total / (double) pop.size();
    }

    /**
     * Mesure la diversité génétique via l'échantillonnage de la distance de Hamming (Correction : .getGenes()).
     */
    private double averageHammingDistance(List<Individual> pop, int samples) {
        double avgHam = 0;
        int n = pop.size();
        if (n < 2) return 0;
        
        for (int i = 0; i < samples; i++) {
            Individual a = pop.get(random.nextInt(n));
            Individual b = pop.get(random.nextInt(n));
            int diff = 0;
            for (int v = 0; v < numVertices; v++) {
                if (a.getGenes()[v] != b.getGenes()[v]) diff++;
            }
            avgHam += diff;
        }
        return avgHam / samples;
    }

    /**
     * Régule dynamiquement les taux pour éviter les convergences prématurées (stagnation).
     */
    private void updateAdaptiveParameters(double avgHam, double avgConf) {
        double normHam = avgHam / Math.max(1, numVertices);
        double lowDiversityThreshold = 0.12;
        double highConflictThreshold = Math.max(1.0, avgConf * 1.2);

        if (normHam < lowDiversityThreshold) {
            mutationRate = Math.min(0.6, mutationRate * 1.8 + 0.01);
            crossoverRate = Math.max(0.4, crossoverRate * 0.85);
            tournamentSize = Math.max(2, tournamentSize - 1);
        } else {
            mutationRate = Math.max(baseMutationRate * 0.5, mutationRate * 0.95);
            crossoverRate = Math.min(baseCrossoverRate, crossoverRate * 1.02);
        }

        if (avgConf > highConflictThreshold) {
            elitism = Math.min(popSize / 5, Math.max(elitism, Math.max(2, popSize / 15)));
            mutationRate = Math.min(0.5, mutationRate + 0.02);
        } else {
            int defaultElit = Math.max(2, popSize / 20);
            if (elitism > defaultElit) elitism = Math.max(defaultElit, elitism - 1);
        }

        mutationRate = Math.max(0.001, Math.min(0.6, mutationRate));
        crossoverRate = Math.max(0.3, Math.min(0.99, crossoverRate));
    }

    public Individual tournamentSelection(List<Individual> pop, StringBuilder logs) {
        int tSize = Math.max(2, tournamentSize);
        Individual best = pop.get(random.nextInt(pop.size()));
        
        for (int i = 1; i < tSize; i++) {
            Individual ind = pop.get(random.nextInt(pop.size()));
            if (ind.getFitness() > best.getFitness()) { // Correction : .getFitness()
                best = ind;
            }
        }
        return best;
    }

    public Individual[] crossoverAndMutate(Individual p1, Individual p2, StringBuilder logs) {
        int[] c1 = new int[numVertices];
        int[] c2 = new int[numVertices];
        
        if (random.nextDouble() < crossoverRate) {
            int point = random.nextInt(numVertices);
            for (int i = 0; i < numVertices; i++) {
                if (i < point) { 
                    c1[i] = p1.getGenes()[i]; // Correction : .getGenes()
                    c2[i] = p2.getGenes()[i]; 
                } else { 
                    c1[i] = p2.getGenes()[i]; 
                    c2[i] = p1.getGenes()[i]; 
                }
            }
        } else {
            c1 = p1.getGenes().clone(); 
            c2 = p2.getGenes().clone();
        }

        Individual child1 = new Individual(c1);
        Individual child2 = new Individual(c2);

        targetedMutation(child1, mutationRate);
        targetedMutation(child2, mutationRate);

        child1.evaluate(adjMatrix, numVertices);
        child2.evaluate(adjMatrix, numVertices);

        return new Individual[]{child1, child2};
    }

    /**
     * Mutation ciblée : corrige prioritairement les sommets en conflit de couleur.
     */
    private void targetedMutation(Individual ind, double mutProb) {
        List<Integer> conflictVerts = new ArrayList<>();
        int[] genes = ind.getGenes(); // Correction : .getGenes()
        
        for (int u = 0; u < numVertices; u++) {
            for (int v = 0; v < numVertices; v++) {
                if (adjMatrix[u][v] && genes[u] == genes[v]) { 
                    conflictVerts.add(u); 
                    break; 
                }
            }
        }
        
        if (conflictVerts.size() < Math.max(1, numVertices / 10)) {
            for (int i = 0; i < numVertices; i++) {
                if (random.nextDouble() < mutProb) {
                    genes[i] = random.nextInt(kColors);
                }
            }
            return;
        }
        
        int toMutate = Math.max(1, conflictVerts.size() * 30 / 100);
        for (int i = 0; i < toMutate; i++) {
            int idx = conflictVerts.get(random.nextInt(conflictVerts.size()));
            int bestC = genes[idx];
            int bestConf = Integer.MAX_VALUE;
            
            for (int c = 0; c < kColors; c++) {
                int conf = 0;
                for (int v = 0; v < numVertices; v++) {
                    if (adjMatrix[idx][v] && genes[v] == c) {
                        conf++;
                    }
                }
                if (conf < bestConf) {
                    bestConf = conf;
                    bestC = c;
                }
            }
            genes[idx] = bestC;
        }
    }

    /**
     * Moteur principal de l'algorithme génétique synchronisé avec l'interface graphique.
     */
    public void runAlgorithmWithUI(JTextArea resultArea) {
        long startTime = System.currentTimeMillis(); 
        List<Individual> population = new ArrayList<>();
        
        // 1. Initialisation de la population de départ
        for (int i = 0; i < popSize; i++) {
            Individual ind = new Individual(numVertices, kColors, random);
            ind.evaluate(adjMatrix, numVertices);
            population.add(ind);
        }

        // 2. Boucle générationnelle
        for (int gen = 1; gen <= maxGenerations; gen++) {
            // Correction des accès aux propriétés privées (.getFitness())
            Collections.sort(population, (a, b) -> Double.compare(b.getFitness(), a.getFitness()));
            Individual bestInd = population.get(0);

            // Suivi de la stagnation (.getConflicts())
            if (bestInd.getConflicts() < bestSoFarConflicts) {
                bestSoFarConflicts = bestInd.getConflicts();
                noImproveGens = 0;
            } else {
                noImproveGens++;
            }

            // Mise à jour de l'UI globale
            BColoringApp.setCurrentGeneration(gen);
            BColoringApp.setBestSolution(bestInd);
            
            if (panel != null) {
                panel.repaint();
            }

            // --- Étape 1 : Journalisation des étapes majeures ---
            if (gen % 50 == 0 || gen == 1 || bestInd.getConflicts() == 0) {
                final String logText = String.format(
                    "Génération %d : Meilleurs conflits = %d | Fitness = %.4f\n",
                    gen,
                    bestInd.getConflicts(),
                    bestInd.getFitness()
                );
                SwingUtilities.invokeLater(() -> resultArea.append(logText));
            }

            // --- Étape 2 : Condition d'arrêt idéale ou dernière génération ---
            if (bestInd.getConflicts() == 0 || gen == maxGenerations) {
                long endTime = System.currentTimeMillis();
                long totalTime = endTime - startTime;

                final int finalGen = gen;
                final String finalVector = bestInd.toVectorString();
                final int finalConflicts = bestInd.getConflicts();

                StringBuilder output = new StringBuilder();
                output.append("\n==================================================\n");
                output.append(String.format(" k= %d -> population %d max generation %d\n", kColors, popSize, maxGenerations));
                output.append(" MÉTAHEURISTIQUE TERMINÉE \n");
                output.append(String.format("Génération d'arrêt : %d\n", finalGen));
                output.append(String.format("Vecteur final optimal : %s\n", finalVector));
                output.append(String.format("Conflits résiduels : %d\n\n", finalConflicts));
                output.append("--- RÉSUMÉ ---\n");
                output.append(String.format(
                    "NBsommet=%d | NB d'arrêt=%d | MAXdegree=%d | k-colors=%d | popsiz=%d | cross=%.3f | mutat=%.3f | MaxGen=%d | Temps=%d ms | Conflits=%d\n",
                    numVertices, finalGen, BColoringApp.getMaxDegree(), kColors, popSize, crossoverRate, mutationRate, maxGenerations, totalTime, finalConflicts
                ));
                output.append("==================================================\n");

                SwingUtilities.invokeLater(() -> resultArea.append(output.toString()));
                break;
            }

            // --- Étape 3 : Gestion de l'Élitisme ---
            List<Individual> nextPop = new ArrayList<>();
            for (int i = 0; i < elitism; i++) {
                nextPop.add(population.get(i));
            }

            // --- Étape 4 : Adaptation dynamique des paramètres ---
            double avgHam = averageHammingDistance(population, 20);
            double avgConf = averageConflicts(population);
            updateAdaptiveParameters(avgHam, avgConf);

            // --- Étape 5 : Sélection, Croisement et Mutation ---
            while (nextPop.size() < popSize) {
                Individual parent1 = tournamentSelection(population, null);
                Individual parent2 = tournamentSelection(population, null);
                Individual[] children = crossoverAndMutate(parent1, parent2, null);
                
                nextPop.add(children[0]);
                if (nextPop.size() < popSize) {
                    nextPop.add(children[1]);
                }
            }
            population = nextPop;
        }
    }

    /**
     * Vérifie si la solution actuelle respecte strictement les contraintes de la b-coloration.
     */
    public String verifierContraintesBColoring(Individual solution) {
        if (solution == null) {
            return "⚠️ Erreur : Aucune solution n'a encore été générée.\n";
        }

        StringBuilder rapport = new StringBuilder();
        rapport.append("\n=== DIAGNOSTIC STRICT DU B-COLORING ===\n");

        int conflits = 0;
        int[] genes = solution.getGenes(); 

        for (int u = 0; u < numVertices; u++) {
            for (int v = u + 1; v < numVertices; v++) {
                if (adjMatrix[u][v] && genes[u] == genes[v]) {
                    conflits++;
                }
            }
        }

        if (conflits > 0) {
            rapport.append(String.format("❌ ÉCHEC : Ce n'est pas une coloration propre. Conflits = %d\n", conflits));
        } else {
            rapport.append("✅ SUCCÈS : Coloration propre validée (0 conflit).\n");
        }

        boolean[] couleurAUnPivot = new boolean[kColors];
        int[] pivotsParCouleur = new int[kColors];
        java.util.Arrays.fill(pivotsParCouleur, -1);

        for (int v = 0; v < numVertices; v++) {
            int couleurV = genes[v];
            if (couleurV >= kColors) {
                continue;
            }

            boolean[] couleursVoisines = new boolean[kColors];
            for (int neighbor = 0; neighbor < numVertices; neighbor++) {
                if (adjMatrix[v][neighbor]) {
                    int c = genes[neighbor];
                    if (c < kColors) {
                        couleursVoisines[c] = true;
                    }
                }
            }

            boolean estPivot = true;
            for (int c = 0; c < kColors; c++) {
                if (c != couleurV && !couleursVoisines[c]) {
                    estPivot = false;
                    break;
                }
            }

            if (estPivot) {
                couleurAUnPivot[couleurV] = true;
                pivotsParCouleur[couleurV] = v;
            }
        }

        boolean contrainteBColoringRespectee = true;
        rapport.append("--- Analyse des Sommets Pivots par Couleur ---\n");
        for (int c = 0; c < kColors; c++) {
            if (couleurAUnPivot[c]) {
                rapport.append(String.format("  • Couleur %d : OK -> Sommet pivot : V%d\n", c, (pivotsParCouleur[c] + 1)));
            } else {
                rapport.append(String.format("  • Couleur %d : ❌ MANQUE -> Aucun sommet pivot trouvé !\n", c));
                contrainteBColoringRespectee = false;
            }
        }

        rapport.append("---------------------------------------------\n");
        if (conflits == 0 && contrainteBColoringRespectee) {
            rapport.append("🎉 VERDICT : Le graphe est un B-COLORING VALIDE !\n");
        } else {
            rapport.append("⚠️ VERDICT : Propriétés du B-Coloring non satisfaites.\n");
        }
        rapport.append("=============================================\n");

        return rapport.toString();
    }
}
