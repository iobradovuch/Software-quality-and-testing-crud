package chnu.edu.ua.iobradovuch.repository;

import chnu.edu.ua.iobradovuch.model.Task;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TaskRepository extends MongoRepository<Task, String> {
}

