package com.example.service;

import com.example.entity.Task;
import com.example.entity.User;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import javax.persistence.TypedQuery;
import java.io.Serializable;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class TaskService implements Serializable {
    private static EntityManagerFactory emf;
    
    static {
        initializeEntityManagerFactory();
    }
    
    private static void initializeEntityManagerFactory() {
        try {
            System.out.println("Initializing EntityManagerFactory for TaskService...");
            emf = Persistence.createEntityManagerFactory("taskManagerPU");
            System.out.println("EntityManagerFactory initialized successfully for TaskService");
        } catch (Exception e) {
            System.err.println("Failed to create EntityManagerFactory in TaskService: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static EntityManagerFactory getEmf() {
        if (emf == null) {
            synchronized (TaskService.class) {
                if (emf == null) {
                    initializeEntityManagerFactory();
                }
            }
        }
        return emf;
    }

    public Task getTaskById(Long id) {
        if (id == null) {
            return null;
        }
        EntityManager em = getEmf().createEntityManager();
        try {
            return em.createQuery(
                "SELECT t FROM Task t LEFT JOIN FETCH t.assignedTo WHERE t.id = :id", Task.class)
                .setParameter("id", id)
                .getSingleResult();
        } catch (Exception e) {
            System.err.println("Error finding task by ID " + id + ": " + e.getMessage());
            return null;
        } finally {
            em.close();
        }
    }

    public List<Task> getAllTasks() {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Task> query = em.createQuery(
                "SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.assignedTo ORDER BY t.priority DESC, t.dueDate ASC", Task.class);
            List<Task> tasks = query.getResultList();
            // Initialize all proxies while entity manager is still open
            for (Task task : tasks) {
                if (task.getAssignedTo() != null) {
                    task.getAssignedTo().getFullName(); // Force proxy initialization
                }
            }
            return tasks;
        } finally {
            em.close();
        }
    }
    
    public List<Task> getTasksByUser(User user) {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Task> query = em.createQuery(
                "SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.assignedTo WHERE t.assignedTo = :user ORDER BY t.priority DESC, t.dueDate ASC", Task.class);
            query.setParameter("user", user);
            List<Task> tasks = query.getResultList();
            // Initialize all proxies while entity manager is still open
            for (Task task : tasks) {
                if (task.getAssignedTo() != null) {
                    task.getAssignedTo().getFullName(); // Force proxy initialization
                }
            }
            return tasks;
        } finally {
            em.close();
        }
    }
    
    public List<Task> getPendingTasks() {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Task> query = em.createQuery(
                "SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.assignedTo WHERE t.completed = false ORDER BY t.priority DESC, t.dueDate ASC", Task.class);
            List<Task> tasks = query.getResultList();
            // Initialize all proxies while entity manager is still open
            for (Task task : tasks) {
                if (task.getAssignedTo() != null) {
                    task.getAssignedTo().getFullName(); // Force proxy initialization
                }
            }
            return tasks;
        } finally {
            em.close();
        }
    }
    
    public List<Task> getOverdueTasks() {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Task> query = em.createQuery(
                "SELECT DISTINCT t FROM Task t LEFT JOIN FETCH t.assignedTo WHERE t.completed = false AND t.dueDate < :now ORDER BY t.dueDate ASC", Task.class);
            query.setParameter("now", new Date());
            List<Task> tasks = query.getResultList();
            // Initialize all proxies while entity manager is still open
            for (Task task : tasks) {
                if (task.getAssignedTo() != null) {
                    task.getAssignedTo().getFullName(); // Force proxy initialization
                }
            }
            return tasks;
        } finally {
            em.close();
        }
    }

    public Task saveTask(Task task) {
        EntityManager em = getEmf().createEntityManager();
        try {
            em.getTransaction().begin();
            task.setUpdatedDate(new Date());
            Task saved = em.merge(task);
            em.getTransaction().commit();
            return saved;
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw new RuntimeException("Failed to save task", e);
        } finally {
            em.close();
        }
    }

    public Task updateTask(Task task) {
        return saveTask(task); // Alias for saveTask
    }

    public void deleteTask(Long taskId) {
        EntityManager em = getEmf().createEntityManager();
        try {
            em.getTransaction().begin();
            Task task = em.find(Task.class, taskId);
            if (task != null) {
                em.remove(task);
            }
            em.getTransaction().commit();
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw new RuntimeException("Failed to delete task", e);
        } finally {
            em.close();
        }
    }

    public void toggleTaskCompletion(Long taskId) {
        EntityManager em = getEmf().createEntityManager();
        try {
            em.getTransaction().begin();
            Task task = em.find(Task.class, taskId);
            if (task != null) {
                task.setCompleted(!task.isCompleted());
                task.setUpdatedDate(new Date());
                if (task.isCompleted()) {
                    task.setStatus(Task.Status.COMPLETED);
                } else {
                    task.setStatus(Task.Status.OPEN);
                }
                em.merge(task);
            }
            em.getTransaction().commit();
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw new RuntimeException("Failed to toggle task completion", e);
        } finally {
            em.close();
        }
    }
    
    public Task findById(Long id) {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Task> query = em.createQuery(
                "SELECT t FROM Task t LEFT JOIN FETCH t.assignedTo WHERE t.id = :id", Task.class);
            query.setParameter("id", id);
            Task task = query.getSingleResult();
            // Initialize proxy while entity manager is still open
            if (task != null && task.getAssignedTo() != null) {
                task.getAssignedTo().getFullName(); // Force proxy initialization
            }
            return task;
        } catch (Exception e) {
            return null;
        } finally {
            em.close();
        }
    }
    
    public long getTaskCount() {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Long> query = em.createQuery("SELECT COUNT(t) FROM Task t", Long.class);
            return query.getSingleResult();
        } finally {
            em.close();
        }
    }
    
    public long getCompletedTaskCount() {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Long> query = em.createQuery("SELECT COUNT(t) FROM Task t WHERE t.completed = true", Long.class);
            return query.getSingleResult();
        } finally {
            em.close();
        }
    }
    
    public long getOverdueTaskCount() {
        EntityManager em = getEmf().createEntityManager();
        try {
            TypedQuery<Long> query = em.createQuery(
                "SELECT COUNT(t) FROM Task t WHERE t.completed = false AND t.dueDate < :now", Long.class);
            query.setParameter("now", new Date());
            return query.getSingleResult();
        } finally {
            em.close();
        }
    }
    
    public void initializeSampleTasks() {
        try {
            if (getTaskCount() == 0) {
                System.out.println("Initializing sample tasks...");
                // Sample tasks
            Task task1 = new Task("Setup Development Environment", 
                "Install and configure all necessary development tools and frameworks", 
                addDays(new Date(), 2), Task.Priority.HIGH);
            saveTask(task1);
            
            Task task2 = new Task("Review Project Requirements", 
                "Analyze and document all functional and non-functional requirements", 
                addDays(new Date(), 5), Task.Priority.MEDIUM);
            saveTask(task2);
            
            Task task3 = new Task("Database Schema Design", 
                "Design and create the database schema for the application", 
                addDays(new Date(), 7), Task.Priority.HIGH);
            saveTask(task3);
            
            Task task4 = new Task("User Interface Mockups", 
                "Create wireframes and mockups for all user interfaces", 
                addDays(new Date(), -2), Task.Priority.MEDIUM); // Overdue task
            saveTask(task4);
            
            Task task5 = new Task("Security Assessment", 
                "Conduct security review and implement necessary measures", 
                addDays(new Date(), 14), Task.Priority.CRITICAL);
            saveTask(task5);
                System.out.println("Sample tasks initialized successfully");
            } else {
                System.out.println("Sample tasks already exist, skipping initialization...");
            }
        } catch (Exception e) {
            System.err.println("Error initializing sample tasks: " + e.getMessage());
            // Don't re-throw the exception to prevent application startup failure
        }
    }
    
    private static Date addDays(Date date, int days) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.DATE, days);
        return cal.getTime();
    }
}