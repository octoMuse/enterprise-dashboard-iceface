package com.example.bean;

import com.example.entity.User;
import com.example.service.UserService;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ViewScoped;
import javax.faces.application.FacesMessage;
import javax.faces.context.FacesContext;
import java.io.Serializable;
import java.util.List;

@ManagedBean
@ViewScoped
public class UserBean implements Serializable {
    private UserService userService = new UserService();
    private User newUser = new User();
    private User selectedUser;
    private String action;
    
    public void initializeData() {
        // Initialize any required data
        if (newUser == null) {
            newUser = new User();
        }
    }
    
    public void addUser() {
        try {
            userService.createUser(newUser);
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Success", "User created successfully"));
            newUser = new User(); // Reset form
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "Failed to create user: " + e.getMessage()));
        }
    }
    
    public void editUser(User user) {
        this.selectedUser = user;
        // In a real application, you might navigate to an edit form
        FacesContext.getCurrentInstance().addMessage(null, 
            new FacesMessage(FacesMessage.SEVERITY_INFO, "Info", "Edit functionality would be implemented here"));
    }
    
    public void deleteUser(User user) {
        try {
            userService.deleteUser(user.getId());
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_INFO, "Success", "User deleted successfully"));
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error", "Failed to delete user: " + e.getMessage()));
        }
    }
    
    public List<User> getAllUsers() {
        return userService.getAllUsers();
    }
    
    public long getUserCount() {
        return userService.getUserCount();
    }
    
    public long getAdminCount() {
        return userService.getAdminCount();
    }
    
    public long getRegularUserCount() {
        return getUserCount() - getAdminCount();
    }
    
    // Getters and setters
    public User getNewUser() {
        return newUser;
    }
    
    public void setNewUser(User newUser) {
        this.newUser = newUser;
    }
    
    public User getSelectedUser() {
        return selectedUser;
    }
    
    public void setSelectedUser(User selectedUser) {
        this.selectedUser = selectedUser;
    }
    
    public String getAction() {
        return action;
    }
    
    public void setAction(String action) {
        this.action = action;
    }
}