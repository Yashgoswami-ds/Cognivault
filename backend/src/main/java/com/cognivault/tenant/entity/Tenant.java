package com.cognivault.tenant.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name ="tenants")
@Getter
@Setter
@NoArgsConstructor
public class Tenant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(nullable = false,length = 150)
    private String name ;

    @Column(nullable = false,length = 150,unique = true)
    private  String slug;

    @Column(nullable = false,length = 50)
    private String status="ACTIVE";

    @Column(name = "created_at",nullable = false,updatable  = false)
    private  LocalDateTime createdAt;


    @Column(name ="updated_at",nullable = false)
    private  LocalDateTime upDatedAt;


    @PrePersist
    protected  void onCreate(){
        LocalDateTime now =LocalDateTime.now();
        createdAt =now;
        upDatedAt=now;
    }
    @PreUpdate
    protected  void  onUpdate(){
        upDatedAt=LocalDateTime.now();
    }

}
