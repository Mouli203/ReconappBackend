package com.mouli.reconapp.dto;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.mouli.reconapp.entity.Empolyee;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeDTO {
    private Long id;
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


    public Empolyee toEntity(){
        return new Empolyee(this.id,this.employeeId,this.employeeName,this.address,this.email,this.contact,this.dob,this.status,this.password,this.role);
    }



}
