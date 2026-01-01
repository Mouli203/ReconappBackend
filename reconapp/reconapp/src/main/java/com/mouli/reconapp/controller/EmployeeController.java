package com.mouli.reconapp.controller;

import com.mouli.reconapp.Exception.EmployeeException;
import com.mouli.reconapp.dto.EmployeeDTO;
import com.mouli.reconapp.dto.ResponseDTO;
import com.mouli.reconapp.service.EmployeeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "http://localhost:3000")
public class EmployeeController {

    @Autowired
    private EmployeeService employeeService;

    // ADD Employee
    @PostMapping("/add")
    public ResponseEntity<ResponseDTO> addEmployee(@RequestBody EmployeeDTO employeeDTO) {
        employeeService.newUser(employeeDTO);
        employeeService.sendEmail(employeeDTO);
        return new ResponseEntity<>(new ResponseDTO("Account Created"), HttpStatus.CREATED);
    }

    // EDIT Employee
    @PutMapping("/edit")
    public ResponseEntity<ResponseDTO> editEmployee(@RequestBody EmployeeDTO employeeDTO) {
        employeeService.updateUser(employeeDTO);
        return ResponseEntity.ok(new ResponseDTO("Account Updated Successfully"));
    }

    // DELETE Employee
    @DeleteMapping("/delete/{employeeId}")
    public ResponseEntity<ResponseDTO> deleteEmployee(@PathVariable String employeeId) {
        employeeService.deleteUser(employeeId);
        return ResponseEntity.ok(new ResponseDTO("Account Deleted Successfully"));
    }
    @GetMapping
    public ResponseEntity<List<EmployeeDTO>> getAllUsers() {
        return ResponseEntity.ok(employeeService.getAllUsers());
    }
}

