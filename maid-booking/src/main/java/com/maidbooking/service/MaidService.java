package com.maidbooking.service;

import com.maidbooking.domain.common.NotFoundException;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.repository.MaidRepository;
import org.springframework.stereotype.Service;

@Service
public class MaidService {

    private final MaidRepository maidRepository;

    public MaidService(MaidRepository maidRepository) {
        this.maidRepository = maidRepository;
    }

    public Maid addMaid(Maid maid) {
        return maidRepository.save(maid);
    }

    public Maid getMaid(String maidId) {
        return maidRepository.findById(maidId)
                .orElseThrow(() -> new NotFoundException("Maid", maidId));
    }
}
