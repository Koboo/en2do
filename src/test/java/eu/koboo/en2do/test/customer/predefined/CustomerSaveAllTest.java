package eu.koboo.en2do.test.customer.predefined;

import eu.koboo.en2do.test.Const;
import eu.koboo.en2do.test.customer.Customer;
import eu.koboo.en2do.test.customer.CustomerRepositoryTest;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class CustomerSaveAllTest extends CustomerRepositoryTest {

    static final String UPDATED_FIRST_NAME = "Updated";

    static List<Customer> customerList;

    @Test
    @Order(1)
    public void cleanUpRepository() {
        List<Customer> customerList = repository.findAll();
        assertNotNull(customerList);
        assertTrue(customerList.isEmpty());
    }

    @Test
    @Order(2)
    public void saveEmptyList() {
        assertTrue(repository.saveAll(List.of()));
        assertEquals(0, repository.countAll());
    }

    @Test
    @Order(3)
    public void insertNewCustomers() {
        customerList = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            customerList.add(createCustomer(i));
        }
        assertTrue(repository.saveAll(customerList));
        assertEquals(15, repository.countAll());
        for (Customer customer : customerList) {
            assertSaved(customer);
        }
    }

    @Test
    @Order(4)
    public void replaceExistingCustomers() {
        for (Customer customer : customerList) {
            customer.setFirstName(UPDATED_FIRST_NAME);
            // A replace must also remove the fields, which are null now.
            customer.setLastName(null);
        }
        assertTrue(repository.saveAll(customerList));
        assertEquals(15, repository.countAll());
        for (Customer customer : customerList) {
            assertSaved(customer);
        }
    }

    @Test
    @Order(5)
    public void saveNewAndExistingCustomers() {
        List<Customer> mixedList = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Customer existingCustomer = customerList.get(i);
            existingCustomer.setFirstName("Mixed");
            mixedList.add(existingCustomer);
            mixedList.add(createCustomer(100 + i));
        }
        assertTrue(repository.saveAll(mixedList));
        assertEquals(20, repository.countAll());
        for (Customer customer : mixedList) {
            assertSaved(customer);
        }
        // The customers, which are not part of the list, must not change.
        for (Customer customer : customerList.subList(5, 15)) {
            assertSaved(customer);
        }
    }

    @Test
    @Order(6)
    public void saveDuplicateUniqueIdKeepsLastCustomer() {
        Customer firstCustomer = createCustomer(200);
        Customer lastCustomer = createCustomer(201);
        lastCustomer.setUniqueId(firstCustomer.getUniqueId());

        assertTrue(repository.saveAll(List.of(firstCustomer, lastCustomer)));
        assertEquals(21, repository.countAll());
        assertSaved(lastCustomer);
    }

    @Test
    @Order(7)
    public void saveNullUniqueIdWritesNothing() {
        Customer existingCustomer = repository.findFirstById(customerList.get(0).getUniqueId());
        assertNotNull(existingCustomer);
        existingCustomer.setFirstName("NotSaved");
        Customer invalidCustomer = createCustomer(300);
        invalidCustomer.setUniqueId(null);

        assertThrows(NullPointerException.class,
            () -> repository.saveAll(List.of(existingCustomer, invalidCustomer)));
        assertEquals(21, repository.countAll());
        assertSaved(customerList.get(0));
    }

    private Customer createCustomer(int customerId) {
        Customer customer = Const.createCustomer();
        customer.setUniqueId(UUID.randomUUID());
        customer.setCustomerId(customerId);
        return customer;
    }

    private void assertSaved(Customer expected) {
        Customer actual = repository.findFirstById(expected.getUniqueId());
        assertNotNull(actual);
        assertEquals(expected.getUniqueId(), actual.getUniqueId());
        assertEquals(expected.getCustomerId(), actual.getCustomerId());
        assertEquals(expected.getFirstName(), actual.getFirstName());
        assertEquals(expected.getLastName(), actual.getLastName());
        assertEquals(expected.getBalance(), actual.getBalance());
        assertEquals(expected.getOrders().size(), actual.getOrders().size());
    }
}
