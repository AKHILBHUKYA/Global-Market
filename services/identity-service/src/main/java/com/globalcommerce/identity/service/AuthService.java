package com.globalcommerce.identity.service;

import com.globalcommerce.identity.config.UserDetailsImpl;
import com.globalcommerce.identity.model.Party;
import com.globalcommerce.identity.model.Person;
import com.globalcommerce.identity.repository.PartyRepository;
import com.globalcommerce.identity.repository.PersonRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService implements UserDetailsService {
    private final PersonRepository personRepository;
    private final PartyRepository partyRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(PersonRepository people, PartyRepository parties, PasswordEncoder encoder) {
        personRepository = people;
        partyRepository = parties;
        passwordEncoder = encoder;
    }

    public boolean emailExists(String email) {
        return personRepository.existsByEmailIgnoreCase(email.trim());
    }

    @Transactional
    public Person register(Person person, Party party) {
        person.setEmail(person.getEmail().trim().toLowerCase(java.util.Locale.ROOT));
        person.setPasswordHash(passwordEncoder.encode(person.getPasswordHash()));
        Party savedParty = partyRepository.save(party);
        person.setParty(savedParty);
        return personRepository.save(person);
    }

    @Transactional(readOnly = true)
    public String getPartyId(String email) {
        return personRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found")).getPartyId().toString();
    }

    @Transactional(readOnly = true)
    public Profile getProfile(String email) {
        Person person = personRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        return new Profile(person.getPartyId().toString(), person.getFirstName(), person.getLastName(),
                person.getEmail());
    }

    public record Profile(String partyId, String firstName, String lastName, String email) {}

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Person person = personRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        return new UserDetailsImpl(person.getEmail(), person.getPasswordHash());
    }
}


