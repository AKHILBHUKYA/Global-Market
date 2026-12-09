package com.globalcommerce.identity.service;

import com.globalcommerce.identity.model.Party;
import com.globalcommerce.identity.model.Person;
import com.globalcommerce.identity.repository.PartyRepository;
import com.globalcommerce.identity.repository.PersonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
public class PartyAnonymizationService {
    private final PersonRepository personRepository;
    private final PartyRepository partyRepository;

    public PartyAnonymizationService(PersonRepository personRepository, PartyRepository partyRepository) {
        this.personRepository = personRepository;
        this.partyRepository = partyRepository;
    }

    @Transactional
    public void anonymizeParty(String partyId) {
        Party party = partyRepository.findByPartyId(UUID.fromString(partyId))
                .orElseThrow(() -> new IllegalArgumentException("Party not found"));
        personRepository.findById(UUID.fromString(partyId)).ifPresent(person -> anonymize(person));
        party.setPartyType("ANONYMIZED");
    }

    @Transactional
    public void anonymizeAllParties() {
        for (Person person : personRepository.findAll()) {
            anonymize(person);
            partyRepository.findByPartyId(person.getPartyId())
                    .ifPresent(party -> party.setPartyType("ANONYMIZED"));
        }
    }

    private void anonymize(Person person) {
        person.setFirstName("ANONYMIZED");
        person.setLastName("ANONYMIZED");
        person.setEmail("anonymized_" + person.getPartyId() + "@globalcommerce.invalid");
        person.setPasswordHash("!");
    }
}



