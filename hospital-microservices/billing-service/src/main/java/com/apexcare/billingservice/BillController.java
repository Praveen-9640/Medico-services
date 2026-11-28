package com.apexcare.billingservice;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/bills") @CrossOrigin(origins="*")
public class BillController {
 private final BillRepository repo; public BillController(BillRepository r){repo=r;}
 @GetMapping public List<Bill> all(){return repo.findAll();}
 @GetMapping("/{id}") public ResponseEntity<?> one(@PathVariable Integer id){return repo.findById(id).<ResponseEntity<?>>map(ResponseEntity::ok).orElseGet(()->ResponseEntity.notFound().build());}
 @GetMapping("/patient/{id}") public List<Bill> patient(@PathVariable Integer id){return repo.findByPatientId(id);}
 @PostMapping public ResponseEntity<Bill> create(@RequestBody Bill b){if(b.getStatus()==null||b.getStatus().isBlank())b.setStatus("PENDING");return ResponseEntity.status(HttpStatus.CREATED).body(repo.save(b));}
 @PutMapping("/{id}/status") public ResponseEntity<?> status(@PathVariable Integer id,@RequestParam String status){return repo.findById(id).map(x->{x.setStatus(status.toUpperCase());return ResponseEntity.ok(repo.save(x));}).orElseGet(()->ResponseEntity.notFound().build());}
 @DeleteMapping("/{id}") public ResponseEntity<?> delete(@PathVariable Integer id){if(!repo.existsById(id))return ResponseEntity.notFound().build();repo.deleteById(id);return ResponseEntity.ok(Map.of("message","Bill deleted successfully"));}
}