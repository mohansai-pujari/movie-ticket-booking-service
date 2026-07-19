CREATE DATABASE IF NOT EXISTS ticketbooking
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'ticketuser'@'localhost' IDENTIFIED BY 'ticketpass';
GRANT ALL PRIVILEGES ON ticketbooking.* TO 'ticketuser'@'localhost';
FLUSH PRIVILEGES;
