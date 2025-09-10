package com.example.bean;

import com.example.entity.Task;
import com.example.entity.User;
import com.example.service.TaskService;
import com.example.service.UserService;
import javax.faces.application.FacesMessage;
import javax.faces.bean.ManagedBean;
import javax.faces.bean.ManagedProperty;
import javax.faces.bean.ViewScoped;
import javax.faces.context.FacesContext;
import javax.faces.event.ActionEvent;
import java.io.Serializable;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

@ManagedBean(name = "taskBean")
@ViewScoped
public class TaskBean implements Serializable {
    private TaskService taskService = new TaskService();
    private UserService userService = new UserService();
    private Task newTask = new Task();
    private Task selected;
    private List<User> availableUsers;
    private String selectedUserId; // For handling user assignment in forms
    
    // Fields for inline editing - capture UI changes
    private java.util.Map<Long, String> editedTitles = new java.util.HashMap<>();
    private java.util.Map<Long, String> editedDescriptions = new java.util.HashMap<>();
    private java.util.Map<Long, String> editedPriorities = new java.util.HashMap<>();
    private java.util.Map<Long, java.util.Date> editedDueDates = new java.util.HashMap<>();
    
    @ManagedProperty(value = "#{authBean}")
    private AuthenticationBean authBean;

    public List<Task> getTasks() {
        try {
            List<Task> tasks = taskService.getAllTasks();
            // Initialize edited maps with current values if they're empty
            if (tasks != null) {
                for (Task task : tasks) {
                    Long id = task.getId();
                    if (!editedTitles.containsKey(id)) {
                        editedTitles.put(id, task.getTitle());
                    }
                    if (!editedDescriptions.containsKey(id)) {
                        editedDescriptions.put(id, task.getDescription());
                    }
                    if (!editedPriorities.containsKey(id)) {
                        editedPriorities.put(id, task.getPriority() != null ? task.getPriority().toString() : "MEDIUM");
                    }
                    if (!editedDueDates.containsKey(id)) {
                        editedDueDates.put(id, task.getDueDate());
                    }
                }
            }
            return tasks;
        } catch (Exception e) {
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error loading tasks: " + e.getMessage(), null));
            return null;
        }
    }
    
    public List<Task> getPendingTasks() {
        return taskService.getPendingTasks();
    }
    
    public List<Task> getOverdueTasks() {
        return taskService.getOverdueTasks();
    }
    
    public List<User> getAvailableUsers() {
        if (availableUsers == null) {
            try {
                availableUsers = userService.getActiveUsers();
                System.out.println("TaskBean: Loaded " + (availableUsers != null ? availableUsers.size() : 0) + " available users");
            } catch (Exception e) {
                System.err.println("TaskBean: Error loading available users: " + e.getMessage());
                availableUsers = new java.util.ArrayList<>(); // Return empty list instead of null
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error loading users: " + e.getMessage(), null));
            }
        }
        return availableUsers;
    }

    public void addTask() {
        try {
            if (newTask.getTitle() != null && !newTask.getTitle().trim().isEmpty()) {
                if (newTask.getDueDate() == null) {
                    Calendar cal = Calendar.getInstance();
                    cal.add(Calendar.DATE, 7);
                    newTask.setDueDate(cal.getTime());
                }
                
                // Set created by to current user
                if (authBean != null && authBean.getCurrentUser() != null) {
                    newTask.setCreatedBy(authBean.getCurrentUser());
                }
                
                // Debug information
                System.out.println("TaskBean: Adding task - Title: " + newTask.getTitle() + 
                    ", Priority: " + newTask.getPriority() + 
                    ", AssignedTo: " + (newTask.getAssignedTo() != null ? newTask.getAssignedTo().getFullName() : "None"));
                
                taskService.saveTask(newTask);
                
                // Clear availableUsers cache to refresh the list
                availableUsers = null;
                
                newTask = new Task(); // Reset form
                selectedUserId = ""; // Reset the selected user ID
                
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Task created successfully", null));
            } else {
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_WARN, "Title is required", null));
            }
        } catch (Exception e) {
            System.err.println("TaskBean: Error creating task: " + e.getMessage());
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error creating task: " + e.getMessage(), null));
        }
    }

    public void saveSelected(ActionEvent event) {
        try {
            System.out.println("TaskBean: saveSelected called for task: " + (selected != null ? selected.getTitle() : "null"));
            if (selected != null) {
                taskService.saveTask(selected);
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Task updated successfully", null));
            }
        } catch (Exception e) {
            System.err.println("TaskBean: Error in saveSelected: " + e.getMessage());
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error updating task: " + e.getMessage(), null));
        }
    }

    public void saveTaskFromUI() {
        System.out.println("TaskBean: saveTaskFromUI called");
        try {
            // Get the task ID from the request parameter
            FacesContext context = FacesContext.getCurrentInstance();
            String taskIdStr = context.getExternalContext().getRequestParameterMap().get("taskId");
            
            if (taskIdStr != null) {
                Long taskId = Long.parseLong(taskIdStr);
                System.out.println("TaskBean: Processing task ID: " + taskId);
                
                // Get the task from database
                Task task = taskService.getTaskById(taskId);
                if (task != null) {
                    System.out.println("TaskBean: Found task: " + task.getTitle());
                    
                    // Get the form data from the request
                    Map<String, String> requestParams = context.getExternalContext().getRequestParameterMap();
                    
                    // Look for the specific field values - the actual field names don't include the task ID
                    String titleFieldName = "form:tasksTable:" + getRowIndexForTask(taskId) + ":title_";
                    String descFieldName = "form:tasksTable:" + getRowIndexForTask(taskId) + ":description_";
                    String priorityFieldName = "form:tasksTable:" + getRowIndexForTask(taskId) + ":priority_";
                    String dueDateFieldName = "form:tasksTable:" + getRowIndexForTask(taskId) + ":dueDate__input";
                    
                    String newTitle = requestParams.get(titleFieldName);
                    String newDescription = requestParams.get(descFieldName);
                    String newPriority = requestParams.get(priorityFieldName);
                    String newDueDate = requestParams.get(dueDateFieldName);
                    
                    System.out.println("TaskBean: Looking for fields:");
                    System.out.println("  Title field: " + titleFieldName + " = " + newTitle);
                    System.out.println("  Description field: " + descFieldName + " = " + newDescription);
                    System.out.println("  Priority field: " + priorityFieldName + " = " + newPriority);
                    System.out.println("  Due Date field: " + dueDateFieldName + " = " + newDueDate);
                    
                    // Print all request parameters to debug
                    System.out.println("TaskBean: All request parameters:");
                    for (Map.Entry<String, String> entry : requestParams.entrySet()) {
                        System.out.println("  " + entry.getKey() + " = " + entry.getValue());
                    }
                    
                    // Update the task if we found values
                    boolean updated = false;
                    if (newTitle != null && !newTitle.trim().isEmpty()) {
                        task.setTitle(newTitle.trim());
                        updated = true;
                        System.out.println("TaskBean: Updated title to: " + newTitle);
                    }
                    if (newDescription != null) {
                        task.setDescription(newDescription.trim());
                        updated = true;
                        System.out.println("TaskBean: Updated description to: " + newDescription);
                    }
                    if (newPriority != null && !newPriority.trim().isEmpty()) {
                        try {
                            task.setPriority(Task.Priority.valueOf(newPriority));
                            updated = true;
                            System.out.println("TaskBean: Updated priority to: " + newPriority);
                        } catch (IllegalArgumentException e) {
                            System.err.println("TaskBean: Invalid priority value: " + newPriority);
                        }
                    }
                    if (newDueDate != null && !newDueDate.trim().isEmpty()) {
                        try {
                            // Parse the date from the string format (yyyy-MM-dd)
                            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
                            java.util.Date parsedDate = sdf.parse(newDueDate);
                            task.setDueDate(parsedDate);
                            updated = true;
                            System.out.println("TaskBean: Updated due date to: " + newDueDate);
                        } catch (Exception e) {
                            System.err.println("TaskBean: Invalid date value: " + newDueDate);
                        }
                    }
                    
                    if (updated) {
                        taskService.updateTask(task);
                        System.out.println("TaskBean: Successfully saved task: " + task.getTitle());
                    } else {
                        System.out.println("TaskBean: No updates found for task: " + task.getTitle());
                    }
                    
                    refreshTasks();
                } else {
                    System.err.println("TaskBean: Task not found with ID: " + taskId);
                }
            } else {
                System.err.println("TaskBean: No taskId parameter found");
            }
        } catch (Exception e) {
            System.err.println("TaskBean: Error saving task from UI: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private int getRowIndexForTask(Long taskId) {
        List<Task> tasks = getTasks();
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId().equals(taskId)) {
                return i;
            }
        }
        return 0; // Default to first row if not found
    }

    public void saveTaskFromUI(Task task) {
        System.out.println("TaskBean: saveTaskFromUI called for task: " + task.getTitle());
        try {
            // At this point, the task object should have the updated values from the UI
            // because JSF has processed the input components during the Update Model Values phase
            taskService.updateTask(task);
            System.out.println("TaskBean: Successfully saved task from UI: " + task.getTitle());
            refreshTasks();
        } catch (Exception e) {
            System.err.println("TaskBean: Error saving task from UI: " + e.getMessage());
            e.printStackTrace();
            // Add faces message here if needed
        }
    }

    public void saveTask(Task task) {
        try {
            if (task != null && task.getId() != null) {
                Long taskId = task.getId();
                
                // Get the edited values from the UI fields
                String editedTitle = editedTitles.get(taskId);
                String editedDescription = editedDescriptions.get(taskId);
                String editedPriority = editedPriorities.get(taskId);
                java.util.Date editedDueDate = editedDueDates.get(taskId);
                
                System.out.println("TaskBean: Saving task - ID: " + taskId + 
                    ", Original Title: '" + task.getTitle() + "'" +
                    ", Edited Title: '" + editedTitle + "'" +
                    ", Edited Description: '" + editedDescription + "'");
                
                // Use edited values if available, otherwise fall back to original
                String finalTitle = editedTitle != null ? editedTitle : task.getTitle();
                String finalDescription = editedDescription != null ? editedDescription : task.getDescription();
                String finalPriority = editedPriority != null ? editedPriority : (task.getPriority() != null ? task.getPriority().toString() : "MEDIUM");
                java.util.Date finalDueDate = editedDueDate != null ? editedDueDate : task.getDueDate();
                
                // Validate that title is not null or empty
                if (finalTitle == null || finalTitle.trim().isEmpty()) {
                    FacesContext.getCurrentInstance().addMessage(null, 
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Title cannot be empty", null));
                    return;
                }
                
                // Refresh the task from database to ensure we have the latest version
                Task dbTask = taskService.getTaskById(taskId);
                if (dbTask != null) {
                    // Update the database task with values from the UI
                    dbTask.setTitle(finalTitle.trim());
                    dbTask.setDescription(finalDescription != null ? finalDescription.trim() : null);
                    dbTask.setPriority(com.example.entity.Task.Priority.valueOf(finalPriority));
                    dbTask.setDueDate(finalDueDate);
                    
                    taskService.saveTask(dbTask);
                    System.out.println("TaskBean: Successfully saved task: " + dbTask.getTitle());
                    FacesContext.getCurrentInstance().addMessage(null, 
                        new FacesMessage(FacesMessage.SEVERITY_INFO, "Task '" + dbTask.getTitle() + "' saved successfully", null));
                    
                    // Clear the edited values after saving
                    editedTitles.remove(taskId);
                    editedDescriptions.remove(taskId);
                    editedPriorities.remove(taskId);
                    editedDueDates.remove(taskId);
                    
                    // Refresh the tasks list to show updated data
                    refreshTasks();
                } else {
                    System.out.println("TaskBean: Could not find task in database with ID: " + taskId);
                    FacesContext.getCurrentInstance().addMessage(null, 
                        new FacesMessage(FacesMessage.SEVERITY_ERROR, "Task not found", null));
                }
            } else {
                System.out.println("TaskBean: Cannot save - task is null");
            }
        } catch (Exception e) {
            System.err.println("TaskBean: Error saving task: " + e.getMessage());
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error saving task: " + e.getMessage(), null));
        }
    }
    
    private void refreshTasks() {
        try {
            // Note: getTasks() method will automatically refresh from database
            System.out.println("TaskBean: Tasks list refreshed");
        } catch (Exception e) {
            System.err.println("TaskBean: Error refreshing tasks: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void deleteSelected(ActionEvent event) {
        try {
            System.out.println("TaskBean: deleteSelected called for task: " + (selected != null ? selected.getTitle() : "null"));
            if (selected != null && selected.getId() != null) {
                System.out.println("TaskBean: Deleting task with ID: " + selected.getId() + ", Title: " + selected.getTitle());
                taskService.deleteTask(selected.getId());
                selected = null; // Clear selection after deletion
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Task deleted successfully", null));
                System.out.println("TaskBean: Task deleted successfully");
            } else {
                System.out.println("TaskBean: No task selected for deletion");
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_WARN, "No task selected for deletion", null));
            }
        } catch (Exception e) {
            System.err.println("TaskBean: Error deleting task: " + e.getMessage());
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error deleting task: " + e.getMessage(), null));
        }
    }

    public void toggleSelected(ActionEvent event) {
        try {
            System.out.println("TaskBean: toggleSelected called for task: " + (selected != null ? selected.getTitle() : "null"));
            if (selected != null && selected.getId() != null) {
                taskService.toggleTaskCompletion(selected.getId());
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Task status updated", null));
            }
        } catch (Exception e) {
            System.err.println("TaskBean: Error in toggleSelected: " + e.getMessage());
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error updating task status: " + e.getMessage(), null));
        }
    }
    
    public void toggleTask(Task task) {
        try {
            System.out.println("TaskBean: toggleTask called for task: " + (task != null ? task.getTitle() : "null"));
            if (task != null && task.getId() != null) {
                taskService.toggleTaskCompletion(task.getId());
                FacesContext.getCurrentInstance().addMessage(null, 
                    new FacesMessage(FacesMessage.SEVERITY_INFO, "Task '" + task.getTitle() + "' status updated", null));
            }
        } catch (Exception e) {
            System.err.println("TaskBean: Error in toggleTask: " + e.getMessage());
            e.printStackTrace();
            FacesContext.getCurrentInstance().addMessage(null, 
                new FacesMessage(FacesMessage.SEVERITY_ERROR, "Error updating task status: " + e.getMessage(), null));
        }
    }
    
    public long getTaskCount() {
        return taskService.getTaskCount();
    }
    
    public long getCompletedTaskCount() {
        return taskService.getCompletedTaskCount();
    }
    
    public long getOverdueTaskCount() {
        return taskService.getOverdueTaskCount();
    }
    
    public void initializeData() {
        taskService.initializeSampleTasks();
        userService.initializeDefaultUsers();
    }

    // Getters and setters
    public Task getNewTask() { return newTask; }
    public void setNewTask(Task newTask) { this.newTask = newTask; }

    public Task getSelected() { return selected; }
    public void setSelected(Task selected) { this.selected = selected; }
    
    public String getSelectedUserId() { 
        // Return the ID of the currently assigned user, or empty string if none
        return (newTask.getAssignedTo() != null) ? newTask.getAssignedTo().getId().toString() : "";
    }
    
    public void setSelectedUserId(String selectedUserId) { 
        this.selectedUserId = selectedUserId;
        // Convert the ID back to a User object and set it on the task
        if (selectedUserId != null && !selectedUserId.trim().isEmpty()) {
            try {
                Long userId = Long.valueOf(selectedUserId);
                User user = userService.findById(userId);
                newTask.setAssignedTo(user);
            } catch (NumberFormatException e) {
                newTask.setAssignedTo(null);
            }
        } else {
            newTask.setAssignedTo(null);
        }
    }
    
    public AuthenticationBean getAuthBean() { return authBean; }
    public void setAuthBean(AuthenticationBean authBean) { this.authBean = authBean; }
    
    // Getters for edited value maps (for JSF EL access)
    public java.util.Map<Long, String> getEditedTitles() { return editedTitles; }
    public java.util.Map<Long, String> getEditedDescriptions() { return editedDescriptions; }
    public java.util.Map<Long, String> getEditedPriorities() { return editedPriorities; }
    public java.util.Map<Long, java.util.Date> getEditedDueDates() { return editedDueDates; }
    
    // Report methods
    public long getPendingTaskCount() {
        return taskService.getTaskCount() - taskService.getCompletedTaskCount();
    }
    
    public double getCompletionPercentage() {
        long total = taskService.getTaskCount();
        if (total == 0) return 0.0;
        return Math.round((taskService.getCompletedTaskCount() * 100.0 / total) * 10) / 10.0;
    }
    
    public List<Task> getRecentTasks() {
        return taskService.getAllTasks(); // In a real app, this would be ordered by updated date
    }
    
    public List<PriorityStat> getPriorityStats() {
        List<PriorityStat> stats = new java.util.ArrayList<>();
        long total = taskService.getTaskCount();
        if (total == 0) return stats;
        
        for (Task.Priority priority : Task.Priority.values()) {
            long count = getTaskCountByPriority(priority);
            double percentage = Math.round((count * 100.0 / total) * 10) / 10.0;
            stats.add(new PriorityStat(priority.toString(), count, percentage));
        }
        return stats;
    }
    
    private long getTaskCountByPriority(Task.Priority priority) {
        // This would be implemented with a proper query in a real application
        return getTasks().stream()
                .filter(t -> t.getPriority() == priority)
                .count();
    }
    
    // Methods for inline editing - get/set edited values
    public String getEditedTitle(Long taskId) {
        String edited = editedTitles.get(taskId);
        if (edited != null) {
            return edited;
        }
        // Return the current title from the task if no edited value
        try {
            Task task = taskService.getTaskById(taskId);
            return task != null ? task.getTitle() : "";
        } catch (Exception e) {
            return "";
        }
    }
    
    public void setEditedTitle(Long taskId, String title) {
        if (title != null) {
            editedTitles.put(taskId, title);
        }
    }
    
    public String getEditedDescription(Long taskId) {
        String edited = editedDescriptions.get(taskId);
        if (edited != null) {
            return edited;
        }
        // Return the current description from the task if no edited value
        try {
            Task task = taskService.getTaskById(taskId);
            return task != null ? task.getDescription() : "";
        } catch (Exception e) {
            return "";
        }
    }
    
    public void setEditedDescription(Long taskId, String description) {
        editedDescriptions.put(taskId, description);
    }
    
    public String getEditedPriority(Long taskId) {
        String edited = editedPriorities.get(taskId);
        if (edited != null) {
            return edited;
        }
        // Return the current priority from the task if no edited value
        try {
            Task task = taskService.getTaskById(taskId);
            return task != null && task.getPriority() != null ? task.getPriority().toString() : "MEDIUM";
        } catch (Exception e) {
            return "MEDIUM";
        }
    }
    
    public void setEditedPriority(Long taskId, String priority) {
        if (priority != null) {
            editedPriorities.put(taskId, priority);
        }
    }
    
    public java.util.Date getEditedDueDate(Long taskId) {
        java.util.Date edited = editedDueDates.get(taskId);
        if (edited != null) {
            return edited;
        }
        // Return the current due date from the task if no edited value
        try {
            Task task = taskService.getTaskById(taskId);
            return task != null ? task.getDueDate() : null;
        } catch (Exception e) {
            return null;
        }
    }
    
    public void setEditedDueDate(Long taskId, java.util.Date dueDate) {
        editedDueDates.put(taskId, dueDate);
    }

    // Inner class for priority statistics
    public static class PriorityStat {
        private String priority;
        private long count;
        private double percentage;
        
        public PriorityStat(String priority, long count, double percentage) {
            this.priority = priority;
            this.count = count;
            this.percentage = percentage;
        }
        
        public String getPriority() { return priority; }
        public long getCount() { return count; }
        public double getPercentage() { return percentage; }
    }
}