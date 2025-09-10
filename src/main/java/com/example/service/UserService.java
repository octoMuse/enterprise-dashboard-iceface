package com.example.service;

import com.example.entity.User;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import javax.persistence.TypedQuery;
import java.io.Serializable;
import java.util.List;

public class UserService implements Serializable {
    private static EntityManagerFactory emf;
    
    static {
        initializeEntityManagerFactory();
    }
    
    private static void initializeEntityManagerFactory() {
        try {
            System.out.println("Initializing EntityManagerFactory for UserService...");
            emf = Persistence.createEntityManagerFactory("taskManagerPU");
            System.out.println("EntityManagerFactory initialized successfully for UserService");
        } catch (Exception e) {
            System.err.println("Failed to create EntityManagerFactory in UserService: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static EntityManagerFactory getEmf() {
        if (emf == null) {
            synchronized (UserService.class) {
                if (emf == null) {
                    initializeEntityManagerFactory();
                }
            }
        }
        return emf;
    }
    
    public User authenticate(String username, String password) {
        EntityManager em = emf.createEntityManager();
        try {
            TypedQuery<User> query = em.createQuery(
                "SELECT u FROM User u WHERE u.username = :username AND u.password = :password AND u.active = true", 
                User.class);
            query.setParameter("username", username);
            query.setParameter("password", password);
            List<User> users = query.getResultList();
            return users.isEmpty() ? null : users.get(0);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            em.close();
        }
    }
    
    public List<User> getAllUsers() {
        EntityManager em = emf.createEntityManager();
        try {
            TypedQuery<User> query = em.createQuery("SELECT u FROM User u ORDER BY u.fullName", User.class);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    public List<User> getActiveUsers() {
        EntityManager em = emf.createEntityManager();
        try {
            TypedQuery<User> query = em.createQuery(
                "SELECT u FROM User u WHERE u.active = true ORDER BY u.fullName", User.class);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    public User saveUser(User user) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            User saved = em.merge(user);
            em.getTransaction().commit();
            return saved;
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw new RuntimeException("Failed to save user", e);
        } finally {
            em.close();
        }
    }
    
    public void deleteUser(Long userId) {
        EntityManager em = emf.createEntityManager();
        try {
            em.getTransaction().begin();
            User user = em.find(User.class, userId);
            if (user != null) {
                user.setActive(false); // Soft delete
                em.merge(user);
            }
            em.getTransaction().commit();
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw new RuntimeException("Failed to delete user", e);
        } finally {
            em.close();
        }
    }
    
    public User findById(Long id) {
        EntityManager em = emf.createEntityManager();
        try {
            return em.find(User.class, id);
        } finally {
            em.close();
        }
    }
    
    public User findByUsername(String username) {
        EntityManager em = emf.createEntityManager();
        try {
            TypedQuery<User> query = em.createQuery(
                "SELECT u FROM User u WHERE u.username = :username", User.class);
            query.setParameter("username", username);
            List<User> users = query.getResultList();
            return users.isEmpty() ? null : users.get(0);
        } finally {
            em.close();
        }
    }
    
    public boolean isUsernameAvailable(String username) {
        return findByUsername(username) == null;
    }
    
    public void initializeDefaultUsers() {
        try {
            // Check if admin user already exists first
            if (findByUsername("admin") != null) {
                System.out.println("Default users already initialized, skipping...");
                return;
            }
            
            System.out.println("Initializing default users...");
            saveUser(new User("admin", "admin123", "admin@company.com", "System Administrator", User.Role.ADMIN));
            saveUser(new User("manager", "manager123", "manager@company.com", "Project Manager", User.Role.MANAGER));
            saveUser(new User("user1", "user123", "user1@company.com", "John Doe", User.Role.USER));
            saveUser(new User("user2", "user123", "user2@company.com", "Jane Smith", User.Role.USER));
            System.out.println("Default users initialized successfully");
        } catch (Exception e) {
            System.err.println("Error initializing default users: " + e.getMessage());
            // Don't re-throw the exception to prevent application startup failure
        }
    }
    
    public User createUser(User user) {
        // Set default values
        user.setCreatedDate(new java.util.Date());
        user.setActive(true);
        return saveUser(user);
    }
    
    public long getUserCount() {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Long> query = em.createQuery("SELECT COUNT(u) FROM User u WHERE u.active = true", Long.class);
            return query.getSingleResult();
        } finally {
            em.close();
        }
    }
    
    public long getAdminCount() {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Long> query = em.createQuery(
                "SELECT COUNT(u) FROM User u WHERE u.active = true AND u.role = :role", Long.class);
            query.setParameter("role", User.Role.ADMIN);
            return query.getSingleResult();
        } finally {
            em.close();
        }
    }
}