package com.example.barber.entity;



import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity 
@Table(name = "service_categories")
@Getter 
@Setter 
@NoArgsConstructor
public class ServiceCategory {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, name = "sort_order")
    private Integer sortOrder = 0;

}
