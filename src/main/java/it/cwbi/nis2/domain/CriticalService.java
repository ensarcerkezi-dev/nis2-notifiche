package it.cwbi.nis2.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "critical_service")
public class CriticalService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(name = "user_base", nullable = false)
    private int userBase;

    protected CriticalService() { }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getUserBase() { return userBase; }
}
