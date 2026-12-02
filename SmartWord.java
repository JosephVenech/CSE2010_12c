/*

  Authors (group members): Joseph Venech, Avery Haughwout, Christopher Blackwell
  Email addresses of group members: jvenech2025@my.fit.edu, ahaughwout2024@my.fit.edu, cblackwell2025@my.fit.edu
  Group name: 12C

  Course: CSE 2010
  Section: 3:30pm

  Description:
    SmartWord uses a Trie data structure to store English words.
    It learns word frequencies from old messages and predicts
    the three most frequently used words matching a typed prefix.
    The Trie maintains the three best predictions at each node.
*/

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
public class SmartWord {

    //Reusable array for guesses
    String[] guesses = new String[3];

    // Trie node
    private static class TrieNode {

        //Each index corresponds to a letter from 'a' to 'z'
        //child nodes accessed in O(1) time
        TrieNode[] children = new TrieNode[26];

        boolean isWord;
        String word;
        int frequency;

        //Three highest-ranked words
        TrieNode best1;
        TrieNode best2;
        TrieNode best3;
    }
    private TrieNode currentNode;
    private TrieNode root;

    // Initialize SmartWord with words.txt
    public SmartWord(String wordFile) {

        root = new TrieNode();

        currentNode = root;

        //Reads file one line at a time
        try (BufferedReader br = new BufferedReader(new FileReader(wordFile))) {

            String line;

            while ((line = br.readLine()) != null) {

                String word = normalize(line.trim());

                if (!word.isEmpty()) {
                    insert(word, 0);
                }
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // Convert to lowercase and remove non-English letters
    private String normalize(String input) {

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < input.length(); i++) {

            char c = Character.toLowerCase(input.charAt(i));

            if (c >= 'a' && c <= 'z') {
                result.append(c);
            }
        }

        return result.toString();
    }


    // Get or create a child node if necessary
    private TrieNode getChild(TrieNode node, char c) {

        int index = c - 'a';

        if (node.children[index] == null) {
            node.children[index] = new TrieNode();
        }

        return node.children[index];
    }

    // Insert a word into the Trie or increases word's frequency
    private void insert(String word, int frequencyIncrease) {

        //Stores visited nodes
        TrieNode[] path = new TrieNode[word.length() + 1];

        TrieNode current = root;
        path[0] = root;

        //traverse the word
        for (int i = 0; i < word.length(); i++) {

            current = getChild(current, word.charAt(i));
            path[i + 1] = current;
        }

        if (!current.isWord) {
            //initialize a newly discovered word
            current.isWord = true;
            current.word = word;

            //Ensure every new word has a minimum frequency of 1
            current.frequency = Math.max(1, frequencyIncrease);

        } else {
            //Increase the frequency of an existing word
            current.frequency += frequencyIncrease;
        }

        // Update predictions along the path
        for (int i = word.length(); i >= 0; i--) {
            updateBest(path[i], current);
        }
    }

    // Compare two candidate words
    //Higher frequencies recieve priority then alphateical order
    private boolean better(TrieNode a, TrieNode b) {

        if (a == null) return false;
        if (b == null) return true;
        //prioritize words with higher frequency
        if (a.frequency != b.frequency) {
            return a.frequency > b.frequency;
        }

        //Break ties with alphabetical order
        return a.word.compareTo(b.word) < 0;
    }

    // Add a candidate to the top three predictions
    private void offer(TrieNode node, TrieNode candidate) {

        if (candidate == null) return;

        if (better(candidate, node.best1)) {
            //shift the existing predictions down
            node.best3 = node.best2;
            node.best2 = node.best1;
            node.best1 = candidate;

        } else if (better(candidate, node.best2)) {

            node.best3 = node.best2;
            node.best2 = candidate;

        } else if (better(candidate, node.best3)) {

            node.best3 = candidate;
        }
    }

    // Update the top three predictions
    private void updateBest(TrieNode node, TrieNode candidate) {
        //Preserve the existing predictions
        TrieNode first = node.best1;
        TrieNode second = node.best2;
        TrieNode third = node.best3;

        // Remove the candidate from its previous position
        node.best1 = null;
        node.best2 = null;
        node.best3 = null;

        // reinsert previous predictions, excluding the updated candidate
        if (first != candidate) offer(node, first);
        if (second != candidate) offer(node, second);
        if (third != candidate) offer(node, third);

        // Insert the updated candidate
        offer(node, candidate);
    }

    //Process message by separating it into words, nomralizing, and updating frequencies
    private void processLine(String line) {
        //Separate words using whitespace
        String[] words = line.trim().split("\\s+");

        for (String originalWord : words) {

            String word = normalize(originalWord);
            //Ignore tokens that contain no English letters
            if (!word.isEmpty()) {
                insert(word, 1);
            }
        }
    }

    // Learn from old vocabulary and word frequenices
    public void processOldMessages(String oldMessageFile) {

        try (BufferedReader br =
                     new BufferedReader(new FileReader(oldMessageFile))) {

            String line;

            while ((line = br.readLine()) != null) {
                processLine(line);
            }

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // Generate three guesses
    //O(1) time per letter
    public String[] guess(
            char letter,
            int letterPosition,
            int wordPosition) {

        // Reset traversal at the beginning of each new word
        if (letterPosition == 0) {
            currentNode = root;
        }

        char c = Character.toLowerCase(letter);

        //Continue traversal from the previous prefix node
        if (c >= 'a' && c <= 'z') {

            if (currentNode != null) {
                currentNode = currentNode.children[c - 'a'];
            }
        }

        // Clear previous guesses
        guesses[0] = null;
        guesses[1] = null;
        guesses[2] = null;

        //No know words match current prefix
        if (currentNode == null) {
            return guesses;
        }

        //Retrieve predictions without searching descendants
        if (currentNode.best1 != null) {
            guesses[0] = currentNode.best1.word;
        }

        if (currentNode.best2 != null) {
            guesses[1] = currentNode.best2.word;
        }

        if (currentNode.best3 != null) {
            guesses[2] = currentNode.best3.word;
        }

        return guesses;
    }

    // Learn from successful and unsuccessful predictions\
    // Correct word recieve frequecy increase of 1 after successful prediction and 2 after unseccessful prediction
    // This gives missed words a greater chance to appear in future predictions
    public void feedback(
            boolean isCorrectGuess,
            String correctWord) {
        //ignore feedback with a correct word
        if (correctWord == null) {
            return;
        }

        String word = normalize(correctWord);

        if (!word.isEmpty()) {
            //Give great weight to words not predicted.
            insert(word, isCorrectGuess ? 1 : 4);
        }
    }
}

