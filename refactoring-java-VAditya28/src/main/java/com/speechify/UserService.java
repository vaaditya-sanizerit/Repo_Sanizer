package com.speechify;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

public class UserService {
    private static final String DB_FILE = "db.json";
    private final ObjectMapper objectMapper;
    private ClientRepository clientRepository;
    private final LRUCache<String, User> cache;

    public UserService() {
        this.objectMapper = new ObjectMapper();
        this.cache = LRUCacheProvider.getUserCache(new CacheLimits(100));
    }

    public CompletableFuture<Boolean> addUser(
            String firstname,
            String surname,
            String email,
            LocalDate dateOfBirth,
            String clientId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (firstname == null || surname == null || email == null) {
                    return false;
                }

                File dbFile = new File(DB_FILE);
                if (!dbFile.exists()) {
                    return false;
                }

                ObjectNode root = (ObjectNode) objectMapper.readTree(dbFile);
                ArrayNode users = (ArrayNode) root.get("users");

                // Check if user with email already exists
                for (int i = 0; i < users.size(); i++) {
                    ObjectNode userNode = (ObjectNode) users.get(i);
                    if (userNode.get("email").asText().equals(email)) {
                        return false;
                    }
                }

                // Check age
                int age = Period.between(dateOfBirth, LocalDate.now()).getYears();
                if (age < 21) {
                    return false;
                }

                // Get client
                clientRepository = new ClientRepository();
                Client client = clientRepository.getById(clientId).join();
                if (client == null) {
                    System.err.println("Client not found");
                    return false;
                }

                // Create user
                User user = new User();
                user.setId(UUID.randomUUID().toString());
                user.setClient(client);
                user.setDateOfBirth(dateOfBirth);
                user.setEmail(email);
                user.setFirstname(firstname);
                user.setSurname(surname);

                // Set credit limit based on client
                if ("VeryImportantClient".equals(client.getName())) {
                    user.setHasCreditLimit(false);
                } else if ("ImportantClient".equals(client.getName())) {
                    user.setHasCreditLimit(true);
                    user.setCreditLimit(10000 * 2);
                } else {
                    user.setHasCreditLimit(true);
                    user.setCreditLimit(10000);
                }

                // Add user to database
                users.add(objectMapper.valueToTree(user));
                objectMapper.writeValue(dbFile, root);
                cache.set(user.getId(), user);
                return true;
            } catch (IOException e) {
                return false;
            }
        });
    }

    public CompletableFuture<Boolean> updateUser(User user) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                if (user == null) {
                    return false;
                }

                File dbFile = new File(DB_FILE);
                if (!dbFile.exists()) {
                    return false;
                }

                ObjectNode root = (ObjectNode) objectMapper.readTree(dbFile);
                ArrayNode users = (ArrayNode) root.get("users");

                // Find and update user
                for (int i = 0; i < users.size(); i++) {
                    ObjectNode userNode = (ObjectNode) users.get(i);
                    if (userNode.get("id").asText().equals(user.getId())) {
                        users.set(i, objectMapper.valueToTree(user));
                        objectMapper.writeValue(dbFile, root);
                        cache.set(user.getId(), user);
                        return true;
                    }
                }
                return false;
            } catch (IOException e) {
                return false;
            }
        });
    }

    public CompletableFuture<List<User>> getAllUsers() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                List<User> userList = new ArrayList<>();
                if(cache instanceof LRUCacheImpl){
                    LRUCacheImpl<String, user> impl = (LRUCacheImpl<String, User>) cache;
                    cachedUsers.addAll(impl.values());
                }
                if(!cachedUsers.isEmpty()) return cachedUsers;

                File dbFile = new File(DB_FILE);
                if (!dbFile.exists()) {
                    return new ArrayList<>();
                }

                ObjectNode root = (ObjectNode) objectMapper.readTree(dbFile);
                ArrayNode users = (ArrayNode) root.get("users");

                for (int i = 0; i < users.size(); i++) {
                    User user = objectMapper.treeToValue(users.get(i), User.class);
                    userList.add(user);
                    cache.set(user.getId(), user);
                }
                return userList;
            } catch (IOException e) {
                return new ArrayList<>();
            }
        });
    }

    public CompletableFuture<User> getUserByEmail(String email) {
        return CompletableFuture.supplyAsync(() -> {
            for(User u: cache.values()){
                if(u.getEmail().equals(email)) return u;
            }
            try {
                if(cache instanceof LRUCacheImpl){
                    LRUCacheimpl<String, User> impl = (LRUCacheImpl<String, User>) cache;
                    for(User u : impl.values()){
                        if(u.getEmail().equals(email)){
                            return u;
                        }
                    }
                }
                File dbFile = new File(DB_FILE);
                if (!dbFile.exists()) {
                    return null;
                }

                ObjectNode root = (ObjectNode) objectMapper.readTree(dbFile);
                ArrayNode users = (ArrayNode) root.get("users");

                for (int i = 0; i < users.size(); i++) {
                    ObjectNode userNode = (ObjectNode) users.get(i);
                    if (userNode.get("email").asText().equals(email)) {
                        User foundUser =  objectMapper.treeToValue(userNode, User.class);
                        cache.set(foundUser.getId(), foundUser);
                        return foundUser;
                    }
                }
                return null;
            } catch (IOException e) {
                return null;
            }
        });
    }
} 