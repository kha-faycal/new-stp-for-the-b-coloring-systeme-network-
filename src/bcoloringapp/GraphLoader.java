package bcoloringapp;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.Arrays;

/**
 * Utilitaire de chargement de graphes au format standard DIMACS.
 * Fournit également des fonctions d'analyse structurelle (calcul des degrés).
 */
public class GraphLoader {
    
    /**
     * Charge un graphe depuis un fichier au format DIMACS et remplit la matrice d'adjacence.
     * Utilise le pattern try-with-resources pour éviter les fuites de mémoire.
     */
    public static void loadFromDIMACS(File file, boolean[][] adjMatrix, int numVertices) throws IOException {
        // Réinitialisation propre de la matrice d'adjacence
        for (int i = 0; i < numVertices; i++) {
            Arrays.fill(adjMatrix[i], false);
        }

        // Ouverture sécurisée du flux de lecture (Fermeture automatique garantie)
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                
                // Ignore les lignes vides, les commentaires (c) et la ligne de configuration (p)
                if (line.isEmpty() || line.startsWith("c") || line.startsWith("p")) {
                    continue;
                }

                // Traitement des lignes d'arêtes (e u v)
                if (line.startsWith("e")) {
                    String[] tokens = line.split("\\s+");
                    if (tokens.length >= 3) {
                        // Conversion des indices DIMACS (commencent à 1) vers les indices Java (commencent à 0)
                        int u = Integer.parseInt(tokens[1]) - 1;
                        int v = Integer.parseInt(tokens[2]) - 1;
                        
                        // Sécurité contre les débordements d'index du tableau
                        if (u >= 0 && u < numVertices && v >= 0 && v < numVertices) {
                            adjMatrix[u][v] = true;
                            adjMatrix[v][u] = true;
                        }
                    }
                }
            }
        }
    }

    /**
     * Calcule et retourne le degré d'un sommet spécifique (le nombre de ses voisins).
     */
    public static int getDegre(int vertex, boolean[][] adjMatrix, int numVertices) {
        int degre = 0;
        for (int neighbor = 0; neighbor < numVertices; neighbor++) {
            if (adjMatrix[vertex][neighbor]) {
                degre++;
            }
        }
        return degre;
    }
}
