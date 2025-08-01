# Out Of Memory Management

There are two places we can write files when they begin to be downloaded.
1. Memory or RAM
2. Disk

For the sake of speed, let's make these notes:
1. 

Variables:

IN_FLIGHT_MEMORY_JOB_SIZE - total size of jobs queued for RAM

IN_FLIGHT_DISK_JOB_SIZE - total size of jobs queued for disk

TOTAL_MEMORY_AVAILABLE - how much RAM I am devoting to jobs minus app overhead (threads, byte streams, queue, etc.)

TOTAL_DISK_AVAILABLE - pre-determined amount (ex. 50 GB)

DISK_BUFFER - pre-determined amount that I want to leave free from TOTAL_DISK_AVAILABLE (ex. 5 GB)

MEMORY_QUEUED - number of jobs queued for memory

DISK_QUEUED - number of jobs queued for disk

DISK_THRESHOLD - if a file is greater than DISK size, then I am reading it to memory