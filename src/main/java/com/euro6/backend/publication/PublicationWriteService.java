package com.euro6.backend.publication;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PublicationWriteService {

    private final PublicationRepository publicationRepository;
    private final PublicationIngestMapper ingestMapper;

    public PublicationWriteService(
            PublicationRepository publicationRepository, PublicationIngestMapper ingestMapper) {
        this.publicationRepository = publicationRepository;
        this.ingestMapper = ingestMapper;
    }

    @Transactional
    public void upsert(Publication incoming) {
        publicationRepository
                .findByPaperId(incoming.getPaperId())
                .ifPresentOrElse(
                        existing -> {
                            ingestMapper.copyInto(existing, incoming);
                            publicationRepository.save(existing);
                        },
                        () -> publicationRepository.save(incoming));
    }
}
