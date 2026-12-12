package com.theodore.mandarinsrs.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity 
@Table(name = "users")
public class User {

    @Id
    @Column(name="username", nullable=false, length=30)
    private String username;

    @Column(name="password", nullable=false, length=60)
    private String password;

    @Column(name="hsk", nullable=false, length=1)
    private int hsk;

    public User() {}

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public int getHsk()
    {
        return hsk;
    }

    public void setHsk(int hsk)
    {
        this.hsk = hsk;
    }
}
