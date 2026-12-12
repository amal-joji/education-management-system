package org.visions.ems.util;

import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.time.Year;

@Component
public class CodeGenerator {

    private final MongoTemplate mongoTemplate;

    public CodeGenerator(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    public String nextStudentCode() {
        long seq = nextSequence("student_code");
        return String.format("VGE-%d-%04d", Year.now().getValue(), seq);
    }

    public String nextVolunteerCode() {
        long seq = nextSequence("volunteer_code");
        return String.format("VOL-%d-%03d", Year.now().getValue(), seq);
    }

    private long nextSequence(String key) {
        Query query = Query.query(Criteria.where("_id").is(key));
        Update update = new Update().inc("seq", 1);
        FindAndModifyOptions options = FindAndModifyOptions.options().returnNew(true).upsert(true);
        Counter counter = mongoTemplate.findAndModify(query, update, options, Counter.class, "counters");
        return counter != null ? counter.seq : 1L;
    }

    private static class Counter {
        @SuppressWarnings("unused")
        public String id;
        public long seq;
    }
}
