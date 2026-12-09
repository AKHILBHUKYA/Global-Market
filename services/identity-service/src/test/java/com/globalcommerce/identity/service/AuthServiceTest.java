package com.globalcommerce.identity.service;

import com.globalcommerce.identity.config.UserDetailsImpl;
import com.globalcommerce.identity.model.Party;
import com.globalcommerce.identity.model.Person;
import com.globalcommerce.identity.repository.PartyRepository;
import com.globalcommerce.identity.repository.PersonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock PersonRepository people;
    @Mock PartyRepository parties;
    @Mock PasswordEncoder encoder;
    @InjectMocks AuthService service;

    @Test
    void registerNormalizesEmailAndPersistsOnlyEncodedPassword() {
        when(encoder.encode("correct horse battery")).thenReturn("bcrypt-value");
        when(parties.save(any(Party.class))).thenAnswer(call -> {
            Party party = call.getArgument(0);
            party.setPartyId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
            return party;
        });
        when(people.save(any(Person.class))).thenAnswer(call -> {
            Person person = call.getArgument(0);
            person.setPartyId(person.getParty().getPartyId());
            return person;
        });

        Person registration = new Person("Ada", "Lovelace", " ADA@example.com ");
        registration.setPasswordHash("correct horse battery");
        Person saved = service.register(registration, new Party("INDIVIDUAL"));

        assertEquals("ada@example.com", saved.getEmail());
        assertEquals("bcrypt-value", saved.getPasswordHash());
        assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000001"), saved.getPartyId());
        verify(encoder).encode("correct horse battery");
    }

    @Test
    void loginLookupUsesCaseInsensitiveEmailAndStoredHash() {
        Person person = new Person("Ada", "Lovelace", "ada@example.com");
        person.setPasswordHash("bcrypt-value");
        when(people.findByEmailIgnoreCase("ADA@EXAMPLE.COM")).thenReturn(java.util.Optional.of(person));

        UserDetailsImpl details = (UserDetailsImpl) service.loadUserByUsername("ADA@EXAMPLE.COM");

        assertEquals("ada@example.com", details.getUsername());
        assertEquals("bcrypt-value", details.getPassword());
    }

    @Test
    void unknownEmailIsRejected() {
        when(people.findByEmailIgnoreCase("missing@example.com")).thenReturn(java.util.Optional.empty());
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("missing@example.com"));
    }

    @Test
    void profileReturnsOnlyPublicAccountFields() {
        Person person = new Person("Ada", "Lovelace", "ada@example.com");
        person.setPartyId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        when(people.findByEmailIgnoreCase("ada@example.com")).thenReturn(java.util.Optional.of(person));

        AuthService.Profile profile = service.getProfile("ada@example.com");

        assertEquals("Ada", profile.firstName());
        assertEquals("Lovelace", profile.lastName());
        assertEquals("ada@example.com", profile.email());
        assertEquals("00000000-0000-0000-0000-000000000001", profile.partyId());
    }
}



