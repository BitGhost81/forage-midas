package com.jpmc.midascore;

import com.jpmc.midascore.entity.*;
import com.jpmc.midascore.foundation.Transaction;
import com.jpmc.midascore.repository.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class KafkaTransactionListenerComponent {

    private final UserRepository userRepository;
    private final TransactionRecordRepository transactionRepository;

    public KafkaTransactionListenerComponent(UserRepository userRepository,
                                             TransactionRecordRepository transactionRepository) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
    }

    @KafkaListener(
            topics = "${general.kafka-topic}",
            groupId = "midas-core-group",
            properties = {"auto.offset.reset=earliest"}
    )
    public void listen(Transaction transaction){

        UserRecord sender = userRepository.findById(transaction.getSenderId());
        UserRecord recipient = userRepository.findById(transaction.getRecipientId());

        // ✅ VALIDATION
        if(sender == null || recipient == null) return;

        float amount = (float) transaction.getAmount();

        if(sender.getBalance() < transaction.getAmount()) return;

        // ✅ UPDATE BALANCES


        sender.setBalance(sender.getBalance() - amount);
        recipient.setBalance(recipient.getBalance() + amount);

        userRepository.save(sender);
        userRepository.save(recipient);

        // ✅ SAVE TRANSACTION
        TransactionRecord record = new TransactionRecord(
                transaction.getAmount(), sender, recipient
        );

        transactionRepository.save(record);
    }
}