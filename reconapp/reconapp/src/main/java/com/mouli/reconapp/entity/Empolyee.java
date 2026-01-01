package com.mouli.reconapp.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.mouli.reconapp.dto.EmployeeDTO;
import com.mouli.reconapp.dto.Role;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
public class Empolyee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String employeeId;
    private String employeeName;
    private String address;
    @Column(nullable = false, unique = true)
    private String email;
    private String contact;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dob;
    private String status;
    private String  password;
    private Role role;

    public EmployeeDTO toDTO(){
        return new EmployeeDTO(this.id,this.employeeId,this.employeeName,this.address,this.email,this.contact,this.dob,this.status,this.password,this.role);
    }

}
