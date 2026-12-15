package com.notes.note;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NoteRequestKeyRepository extends JpaRepository<NoteRequestKey, String> {
	@Modifying
	@Query(value = "insert into note_request_keys (request_key, note_id) values (:key, null)", nativeQuery = true)
	void reserve(@Param("key") String key);
}