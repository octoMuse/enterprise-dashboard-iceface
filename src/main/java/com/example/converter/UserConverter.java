package com.example.converter;

import com.example.entity.User;
import com.example.service.UserService;
import javax.faces.component.UIComponent;
import javax.faces.context.FacesContext;
import javax.faces.convert.Converter;
import javax.faces.convert.FacesConverter;
import java.io.Serializable;

@FacesConverter(value = "userConverter")
public class UserConverter implements Converter, Serializable {
    private static final long serialVersionUID = 1L;
    
    @Override
    public Object getAsObject(FacesContext context, UIComponent component, String value) {
        System.out.println("UserConverter.getAsObject called with value: '" + value + "'");
        
        // Handle empty/null values (including the "-- Select User --" option)
        if (value == null || value.trim().isEmpty() || "null".equals(value)) {
            System.out.println("UserConverter: returning null for empty/null value");
            return null;
        }
        
        try {
            Long id = Long.valueOf(value.trim());
            System.out.println("UserConverter: Looking up user with ID: " + id);
            
            UserService userService = new UserService();
            User user = userService.findById(id);
            
            if (user == null) {
                System.err.println("UserConverter: User not found for id: " + id);
                return null;
            }
            
            System.out.println("UserConverter: Found user: " + user.getFullName());
            return user;
            
        } catch (NumberFormatException e) {
            System.err.println("UserConverter: Invalid ID format: '" + value + "' - treating as no selection");
            return null;
        } catch (Exception e) {
            System.err.println("UserConverter: Error finding user: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    @Override
    public String getAsString(FacesContext context, UIComponent component, Object value) {
        System.out.println("UserConverter.getAsString called with value: " + value);
        
        if (value == null) {
            System.out.println("UserConverter: returning empty string for null value");
            return "";
        }
        
        if (value instanceof User) {
            User user = (User) value;
            if (user.getId() != null) {
                String result = String.valueOf(user.getId());
                System.out.println("UserConverter: returning ID: " + result + " for user: " + user.getFullName());
                return result;
            } else {
                System.err.println("UserConverter: User has null ID: " + user.getFullName());
                return "";
            }
        }
        
        // Handle empty strings (like from "-- Select User --" option)
        if (value instanceof String && ((String) value).trim().isEmpty()) {
            System.out.println("UserConverter: returning empty string for empty string value");
            return "";
        }
        
        System.err.println("UserConverter: Unexpected object type for conversion: " + value.getClass().getName() + ", value: " + value);
        return "";
    }
}