package com.globalcommerce.identity.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "person")
public class Person {
    @Id
    private UUID partyId;
    @Column(name = "first_name", length = 100) private String firstName;
    @Column(name = "last_name", length = 100) private String lastName;
    @Column(length = 255, nullable = false) private String email;
    @Column(name = "password_hash", length = 100, nullable = false) private String passwordHash;
    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "party_id")
    private Party party;
    public Person() {}
    public Person(String firstName, String lastName, String email) { this.firstName=firstName; this.lastName=lastName; this.email=email; }
    public UUID getPartyId(){return partyId;} public void setPartyId(UUID partyId){this.partyId=partyId;}
    public String getFirstName(){return firstName;} public void setFirstName(String value){firstName=value;}
    public String getLastName(){return lastName;} public void setLastName(String value){lastName=value;}
    public String getEmail(){return email;} public void setEmail(String value){email=value;}
    public String getPasswordHash(){return passwordHash;} public void setPasswordHash(String value){passwordHash=value;}
    public Party getParty(){return party;} public void setParty(Party value){party=value;}
}

