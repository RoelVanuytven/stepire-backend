package be.stepire.authservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import be.stepire.authservice.dto.StatusResponse;
import be.stepire.authservice.mapper.StatusMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Unit test: test enkel de logica van {@link StatusService}, zonder Spring of databank. */
class StatusServiceUnitTest {

  private static final Instant FIXED_TIME = Instant.parse("2027-01-29T12:00:00Z");

  @Test
  void testGetStatusReturnsNameVersionAndTime() {
    // Arrange
    Clock fixedClock = Clock.fixed(FIXED_TIME, ZoneOffset.UTC);
    StatusService statusService = new StatusService(new StatusMapper(), fixedClock);
    ReflectionTestUtils.setField(statusService, "serviceName", "auth-service");
    ReflectionTestUtils.setField(statusService, "version", "1.2.3");

    // Act
    StatusResponse status = statusService.getStatus();

    // Assert
    assertEquals("auth-service", status.service());
    assertEquals("1.2.3", status.version());
    assertEquals(FIXED_TIME, status.time());
  }
}
