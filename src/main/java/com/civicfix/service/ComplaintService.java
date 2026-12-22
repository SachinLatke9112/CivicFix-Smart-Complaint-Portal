package com.civicfix.service;

import com.civicfix.dto.ComplaintCreateForm;
import com.civicfix.dto.ComplaintUpdateForm;
import com.civicfix.dto.OfficerUpdateForm;
import com.civicfix.entity.Complaint;
import com.civicfix.entity.ComplaintHistory;
import com.civicfix.entity.Department;
import com.civicfix.entity.User;
import com.civicfix.entity.enums.ComplaintPriority;
import com.civicfix.entity.enums.ComplaintStatus;
import com.civicfix.exception.ResourceNotFoundException;
import com.civicfix.repository.ComplaintHistoryRepository;
import com.civicfix.repository.ComplaintRepository;
import com.civicfix.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Contains business logic for creating and managing civic complaints.
 */
@Service
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintHistoryRepository complaintHistoryRepository;
    private final DepartmentRepository departmentRepository;
    private final FileStorageService fileStorageService;

    public ComplaintService(ComplaintRepository complaintRepository,
                            ComplaintHistoryRepository complaintHistoryRepository,
                            DepartmentRepository departmentRepository,
                            FileStorageService fileStorageService) {
        this.complaintRepository = complaintRepository;
        this.complaintHistoryRepository = complaintHistoryRepository;
        this.departmentRepository = departmentRepository;
        this.fileStorageService = fileStorageService;
    }

    /**
     * Submits a new complaint, stores its optional photo, generates a unique tracking code,
     * and records the initial SUBMITTED entry in complaint_history.
     */
    @Transactional
    public Complaint createComplaint(ComplaintCreateForm form, User citizen) {
        String storedFilename = fileStorageService.storeImage(form.getPhoto());

        try {
            Complaint complaint = new Complaint();
            // Temporary unique code until MySQL assigns the auto-increment ID
            complaint.setTrackingCode("TMP-" + UUID.randomUUID().toString().substring(0, 12));
            complaint.setTitle(form.getTitle().trim());
            complaint.setCategory(form.getCategory());
            complaint.setLocation(form.getLocation().trim());
            complaint.setDescription(form.getDescription().trim());
            complaint.setPhotoFilename(storedFilename);
            complaint.setStatus(ComplaintStatus.SUBMITTED);
            complaint.setPriority(ComplaintPriority.MEDIUM);
            complaint.setCitizen(citizen);

            Complaint saved = complaintRepository.save(complaint);

            // Generate human-friendly unique tracking code: e.g. CFX-2026-0001
            String trackingCode = String.format("CFX-%d-%04d", Year.now().getValue(), saved.getId());
            saved.setTrackingCode(trackingCode);
            saved = complaintRepository.save(saved);

            // Automatically create the first history / timeline entry
            ComplaintHistory initialEntry = new ComplaintHistory(
                    saved,
                    null,
                    ComplaintStatus.SUBMITTED,
                    "Complaint submitted by citizen.",
                    citizen
            );
            complaintHistoryRepository.save(initialEntry);

            return saved;
        } catch (RuntimeException e) {
            // Avoid leaving an orphaned photo file on disk if DB persistence fails
            fileStorageService.deleteQuietly(storedFilename);
            throw e;
        }
    }

    /**
     * Compact Java 21 record holding summary counts for the Citizen dashboard.
     */
    public record CitizenStats(long total, long pending, long inProgress, long resolved) {}

    @Transactional(readOnly = true)
    public CitizenStats getCitizenStats(User citizen) {
        long total = complaintRepository.countByCitizen(citizen);
        long pending = complaintRepository.countByCitizenAndStatus(citizen, ComplaintStatus.SUBMITTED)
                + complaintRepository.countByCitizenAndStatus(citizen, ComplaintStatus.UNDER_REVIEW)
                + complaintRepository.countByCitizenAndStatus(citizen, ComplaintStatus.ASSIGNED);
        long inProgress = complaintRepository.countByCitizenAndStatus(citizen, ComplaintStatus.IN_PROGRESS);
        long resolved = complaintRepository.countByCitizenAndStatus(citizen, ComplaintStatus.RESOLVED);
        return new CitizenStats(total, pending, inProgress, resolved);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getCitizenComplaints(User citizen, ComplaintStatus status, String keyword) {
        String cleanKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return complaintRepository.findCitizenComplaints(citizen, status, cleanKeyword);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getCitizenRecentComplaints(User citizen, int limit) {
        List<Complaint> all = complaintRepository.findCitizenComplaints(citizen, null, null);
        return all.size() > limit ? all.subList(0, limit) : all;
    }

    /**
     * Returns a complaint only if it belongs to the signed-in citizen; otherwise throws 404.
     */
    @Transactional(readOnly = true)
    public Complaint getCitizenComplaintDetail(Long complaintId, User citizen) {
        return complaintRepository.findDetailByIdAndCitizen(complaintId, citizen)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
    }

    @Transactional(readOnly = true)
    public List<ComplaintHistory> getHistoryForComplaint(Complaint complaint) {
        return complaintHistoryRepository.findByComplaintWithUser(complaint);
    }

    /**
     * Summary counts displayed on the Administrator dashboard.
     */
    public record AdminStats(
            long total,
            long submitted,
            long inProgress,
            long resolved,
            long rejected,
            long citizens,
            long activeDepartments
    ) {}

    @Transactional(readOnly = true)
    public AdminStats getAdminStats(long totalCitizens, long activeDepartments) {
        long total = complaintRepository.count();
        long submitted = complaintRepository.countByStatus(ComplaintStatus.SUBMITTED)
                + complaintRepository.countByStatus(ComplaintStatus.UNDER_REVIEW);
        long inProgress = complaintRepository.countByStatus(ComplaintStatus.ASSIGNED)
                + complaintRepository.countByStatus(ComplaintStatus.IN_PROGRESS);
        long resolved = complaintRepository.countByStatus(ComplaintStatus.RESOLVED);
        long rejected = complaintRepository.countByStatus(ComplaintStatus.REJECTED);
        return new AdminStats(total, submitted, inProgress, resolved, rejected, totalCitizens, activeDepartments);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getRecentComplaintsForAdmin(int limit) {
        List<Complaint> all = complaintRepository.findAllWithDetails();
        return all.size() > limit ? all.subList(0, limit) : all;
    }

    @Transactional(readOnly = true)
    public List<Complaint> getAdminComplaints(ComplaintStatus status,
                                              ComplaintPriority priority,
                                              Long departmentId,
                                              String keyword) {
        String cleanKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return complaintRepository.findAdminComplaints(status, priority, departmentId, cleanKeyword);
    }

    @Transactional(readOnly = true)
    public Complaint getAdminComplaintDetail(Long complaintId) {
        return complaintRepository.findDetailById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
    }

    /**
     * Updates department assignment, status, and priority, and automatically writes
     * a permanent audit entry to complaint_history.
     */
    @Transactional
    public Complaint updateComplaintByAdmin(Long complaintId, ComplaintUpdateForm form, User admin) {
        Complaint complaint = getAdminComplaintDetail(complaintId);

        ComplaintStatus oldStatus = complaint.getStatus();
        ComplaintPriority oldPriority = complaint.getPriority();
        Long oldDeptId = complaint.getDepartment() != null ? complaint.getDepartment().getId() : null;

        Department newDept = null;
        if (form.getDepartmentId() != null) {
            newDept = departmentRepository.findById(form.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected department not found."));
        }
        Long newDeptId = newDept != null ? newDept.getId() : null;

        String customRemark = (form.getRemark() == null || form.getRemark().isBlank())
                ? null
                : form.getRemark().trim();

        boolean statusChanged = oldStatus != form.getStatus();
        boolean priorityChanged = oldPriority != form.getPriority();
        boolean deptChanged = !Objects.equals(oldDeptId, newDeptId);

        if (!statusChanged && !priorityChanged && !deptChanged && customRemark == null) {
            return complaint; // Nothing changed
        }

        complaint.setDepartment(newDept);
        complaint.setPriority(form.getPriority());
        complaint.setStatus(form.getStatus());

        if (form.getStatus() == ComplaintStatus.RESOLVED && complaint.getResolvedAt() == null) {
            complaint.setResolvedAt(LocalDateTime.now());
        } else if (form.getStatus() != ComplaintStatus.RESOLVED) {
            complaint.setResolvedAt(null);
        }

        Complaint saved = complaintRepository.save(complaint);

        // Build clear audit message combining any automatic change notes + Admin remark
        List<String> notes = new ArrayList<>();
        if (deptChanged) {
            notes.add(newDept != null
                    ? "Assigned to " + newDept.getName() + "."
                    : "Department unassigned.");
        }
        if (priorityChanged) {
            notes.add("Priority changed from " + oldPriority.getDisplayName()
                    + " to " + form.getPriority().getDisplayName() + ".");
        }
        if (statusChanged && customRemark == null) {
            notes.add("Status updated to " + form.getStatus().getDisplayName() + ".");
        }
        if (customRemark != null) {
            notes.add(customRemark);
        }

        ComplaintHistory historyEntry = new ComplaintHistory(
                saved,
                oldStatus,
                form.getStatus(),
                String.join(" ", notes),
                admin
        );
        complaintHistoryRepository.save(historyEntry);

        return saved;
    }

    // ---------------- Department Officer Operations ----------------

    public record OfficerStats(long total, long assigned, long inProgress, long resolved) {}

    @Transactional(readOnly = true)
    public OfficerStats getOfficerStats(Department department) {
        long total = complaintRepository.countByDepartment(department);
        long assigned = complaintRepository.countByDepartmentAndStatus(department, ComplaintStatus.ASSIGNED)
                + complaintRepository.countByDepartmentAndStatus(department, ComplaintStatus.SUBMITTED)
                + complaintRepository.countByDepartmentAndStatus(department, ComplaintStatus.UNDER_REVIEW);
        long inProgress = complaintRepository.countByDepartmentAndStatus(department, ComplaintStatus.IN_PROGRESS);
        long resolved = complaintRepository.countByDepartmentAndStatus(department, ComplaintStatus.RESOLVED);
        return new OfficerStats(total, assigned, inProgress, resolved);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getOfficerComplaints(Department department, ComplaintStatus status, String keyword) {
        String cleanKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return complaintRepository.findOfficerComplaints(department, status, cleanKeyword);
    }

    @Transactional(readOnly = true)
    public List<Complaint> getOfficerRecentComplaints(Department department, int limit) {
        List<Complaint> all = complaintRepository.findOfficerComplaints(department, null, null);
        return all.size() > limit ? all.subList(0, limit) : all;
    }

    @Transactional(readOnly = true)
    public Complaint getOfficerComplaintDetail(Long complaintId, Department department) {
        return complaintRepository.findDetailByIdAndDepartment(complaintId, department)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found in your department."));
    }

    /**
     * Allows a Department Officer to update status and post remarks ONLY for complaints
     * assigned to their own department. Officers cannot reassign departments.
     */
    @Transactional
    public Complaint updateComplaintByOfficer(Long complaintId, OfficerUpdateForm form, User officer) {
        if (officer.getDepartment() == null) {
            throw new ResourceNotFoundException("No department is assigned to your officer account.");
        }

        Complaint complaint = getOfficerComplaintDetail(complaintId, officer.getDepartment());
        ComplaintStatus oldStatus = complaint.getStatus();
        String customRemark = (form.getRemark() == null || form.getRemark().isBlank())
                ? null
                : form.getRemark().trim();

        boolean statusChanged = oldStatus != form.getStatus();
        if (!statusChanged && customRemark == null) {
            return complaint;
        }

        complaint.setStatus(form.getStatus());
        if (form.getStatus() == ComplaintStatus.RESOLVED && complaint.getResolvedAt() == null) {
            complaint.setResolvedAt(LocalDateTime.now());
        } else if (form.getStatus() != ComplaintStatus.RESOLVED) {
            complaint.setResolvedAt(null);
        }

        Complaint saved = complaintRepository.save(complaint);

        String note = (customRemark != null)
                ? customRemark
                : "Status updated to " + form.getStatus().getDisplayName() + " by " + officer.getDepartment().getName() + ".";

        ComplaintHistory historyEntry = new ComplaintHistory(
                saved,
                oldStatus,
                form.getStatus(),
                note,
                officer
        );
        complaintHistoryRepository.save(historyEntry);

        return saved;
    }
}
