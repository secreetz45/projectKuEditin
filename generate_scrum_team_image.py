#!/usr/bin/env python3
"""
Generate a clean, high-resolution Scrum Team Diagram matching the screenshot style:
Light/Clean background, 3 nodes in triangle (Product Owner, ScrumMaster, Development Team)
with bidirectional arrows and full team member names for MediaMatch (KuEditin).
"""

import matplotlib.pyplot as plt
import matplotlib.patches as patches

# Set clean white / transparent background
fig, ax = plt.subplots(figsize=(10, 6.8), dpi=250)
fig.patch.set_facecolor('#FFFFFF')
ax.set_facecolor('#FFFFFF')

ax.set_xlim(0, 100)
ax.set_ylim(0, 100)
ax.axis('off')

# Header
ax.text(50, 93, "SCRUM TEAM STRUCTURE", fontsize=18, fontweight='bold', color='#1E293B', ha='center', fontfamily='sans-serif')
ax.text(50, 87.5, "MediaMatch (KuEditin) - Android Creative Marketplace & Escrow", fontsize=11, color='#64748B', ha='center', fontfamily='sans-serif')

# Coordinates
sm_x, sm_y = 50, 64   # Scrum Master (Top)
po_x, po_y = 22, 28   # Product Owner (Bottom-Left)
dt_x, dt_y = 78, 28   # Development Team (Bottom-Right)

# Bidirectional connecting arrows
arrow_style = dict(arrowstyle="<->", color="#94A3B8", lw=2.5, mutation_scale=20, shrinkA=22, shrinkB=22, zorder=1)
ax.annotate("", xy=(sm_x, sm_y), xytext=(po_x, po_y), arrowprops=arrow_style)
ax.annotate("", xy=(sm_x, sm_y), xytext=(dt_x, dt_y), arrowprops=arrow_style)
ax.annotate("", xy=(po_x, po_y), xytext=(dt_x, dt_y), arrowprops=arrow_style)

# Helper function to draw an avatar circle
def draw_avatar(x, y, r, head_color, body_color):
    # Head
    head = patches.Circle((x, y + r*0.45), r*0.38, facecolor=head_color, edgecolor='#0F172A', linewidth=1.5, zorder=5)
    ax.add_patch(head)
    # Body (Wedge)
    body = patches.Wedge((x, y - r*0.2), r*0.75, 0, 180, facecolor=body_color, edgecolor='#0F172A', linewidth=1.5, zorder=4)
    ax.add_patch(body)

# 1. TOP NODE: SCRUM MASTER
draw_avatar(sm_x, sm_y + 4.5, 4.5, '#38BDF8', '#0284C7')
ax.text(sm_x, sm_y - 2.5, "ScrumMaster", fontsize=13, fontweight='bold', color='#0369A1', ha='center', zorder=6)
ax.text(sm_x, sm_y - 6.5, "Delfia Solianti", fontsize=11, fontweight='bold', color='#0F172A', ha='center', zorder=6)
ax.text(sm_x, sm_y - 10, "Project Manager", fontsize=9, color='#64748B', ha='center', zorder=6)

# 2. LEFT NODE: PRODUCT OWNER
draw_avatar(po_x, po_y + 4.5, 4.5, '#FB923C', '#EA580C')
ax.text(po_x, po_y - 2.5, "Product Owner", fontsize=13, fontweight='bold', color='#C2410C', ha='center', zorder=6)
ax.text(po_x, po_y - 6.5, "Stakeholder / Dosen", fontsize=10.5, fontweight='bold', color='#0F172A', ha='center', zorder=6)
ax.text(po_x, po_y - 10, "Visi & Kebutuhan Sistem", fontsize=9, color='#64748B', ha='center', zorder=6)

# 3. RIGHT NODE: DEVELOPMENT TEAM (Multiple Avatars)
draw_avatar(dt_x - 3.8, dt_y + 8.5, 3.2, '#A78BFA', '#7C3AED') # Left Dev
draw_avatar(dt_x + 3.8, dt_y + 8.5, 3.2, '#34D399', '#059669') # Right Dev
draw_avatar(dt_x, dt_y + 10, 3.6, '#F472B6', '#DB2777')       # Center Dev

ax.text(dt_x, dt_y + 3.2, "Development Team", fontsize=13, fontweight='bold', color='#047857', ha='center', zorder=6)

# Dev Team Card Detail Box
dev_box = patches.FancyBboxPatch((dt_x - 17, dt_y - 23), 34, 23,
                                boxstyle="round,pad=0.8,rounding_size=2",
                                facecolor="#F8FAFC", edgecolor="#CBD5E1", linewidth=1.5, zorder=3)
ax.add_patch(dev_box)

devs = [
    ("M. JUNAIDI. S", "Programmer & DB Specialist"),
    ("Amelia Aprina", "System Analyst"),
    ("Muharani Safika", "UI/UX Designer"),
    ("Safinas", "Administrasi"),
    ("Salwa Aulia", "Dokumentasi & QA")
]

for i, (name, role) in enumerate(devs):
    y_pos = dt_y - 3.2 - (i * 4.2)
    ax.text(dt_x - 15, y_pos, f"{i+1}. {name}", fontsize=8.8, fontweight='bold', color='#0F172A', ha='left', zorder=4)
    ax.text(dt_x - 15, y_pos - 1.8, f"    ({role})", fontsize=7.6, color='#64748B', ha='left', zorder=4)

# Bottom Info Pill
footer_box = patches.FancyBboxPatch((18, 4), 64, 6.5,
                                  boxstyle="round,pad=0.8,rounding_size=3",
                                  facecolor="#F1F5F9", edgecolor="#E2E8F0", linewidth=1, zorder=3)
ax.add_patch(footer_box)
ax.text(50, 7.3, "Kolaborasi Scrum Team MediaMatch (KuEditin)", fontsize=9.5, fontweight='bold', color='#334155', ha='center', zorder=4)
ax.text(50, 4.8, "Transparan • Adaptif • Akuntabel • Berkelanjutan", fontsize=8, color='#64748B', ha='center', zorder=4)

plt.tight_layout()
output_path = "/home/secreetz/Documents/MOBILE/scrum_team.png"
plt.savefig(output_path, dpi=250, bbox_inches='tight', facecolor=fig.get_facecolor(), edgecolor='none')
plt.close()
print("SUCCESS:", output_path)
